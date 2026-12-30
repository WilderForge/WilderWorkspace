package com.wildermods.workspace.capabilities;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.gradle.api.Project;
import org.gradle.api.artifacts.repositories.IvyArtifactRepository;
import org.gradle.plugins.ide.eclipse.model.EclipseModel;
import org.gradle.plugins.ide.eclipse.model.Library;
import org.gradle.testfixtures.ProjectBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.wildermods.workspace.WWProjectContext;
import com.wildermods.workspace.WilderWorkspaceExtension;
import com.wildermods.workspace.WilderWorkspacePluginImpl;

class NativeArtifactsTest {
	@TempDir Path temporary;

	private void jar(WWProjectContext context, String name) throws Exception {
		Path file = libDir(context).resolve(name);
		Files.createDirectories(file.getParent());
		try (var out = new ZipOutputStream(Files.newOutputStream(file))) {
			out.putNextEntry(new ZipEntry("fixture.txt"));
			out.write(name.getBytes(StandardCharsets.UTF_8));
			out.closeEntry();
		}
	}

	private GradleProject project() {
		var project = ProjectBuilder.builder().withProjectDir(temporary.toFile()).build();
		project.getPlugins().apply("java");
		var extension = new WilderWorkspaceExtension(project);
		return new GradleProject(new WWProjectContext(project, extension));
	}

	private Map<String, ModuleInfo> scan(WWProjectContext context) throws Exception {
		var game = new GradleProject(context);
		return new CapabilityHandler(game).scanFlatDirModules(
			game, Set.of(libDir(context).toFile())
		);
	}
	
	private Path libDir(WWProjectContext context) {
		return new GradleProject(context).getGameDir().resolve("lib");
	}

	private void invoke(String name, Class<?> argumentType, Object argument) throws Exception {
		var method = WilderWorkspacePluginImpl.class.getDeclaredMethod(name, argumentType);
		method.setAccessible(true);
		method.invoke(new WilderWorkspacePluginImpl(), argument);
	}

	private void configure(WWProjectContext context) throws Exception {
		invoke("setupCapabilities", WWProjectContext.class, context);
	}

	@Test void nativeRulesCoverEveryLwjglModuleAndKeepThemOutOfDecompilation() throws Exception {
		GradleProject project = project();
		WWProjectContext context = project.getContext();
		
		for (String module : new String[] {"lwjgl", "lwjgl-glfw", "lwjgl-jemalloc", "lwjgl-openal", "lwjgl-opengl", "lwjgl-stb"}) {
			jar(context, module + "-3.3.1.jar");
			jar(context, module + "-3.3.1-natives-linux.jar");
			jar(context, module + "-3.3.1-natives-windows-x86.jar");
			jar(context, module + "-3.2.3-natives-linux.jar");
			jar(context, module + "-3.3.1-natives-macos-arm64.jar");
		}
		jar(context, "lwjgl-nfd.jar");
		jar(context, "lwjgl-nfd-natives-linux.jar");
		jar(context, "lwjgl-nfd-natives-windows.jar");
		jar(context, "lwjgl-nfd-natives-macos.jar");
		var modules = scan(project.getContext());
		assertEquals(7, modules.size());
		for (var module : modules.values()) {
			assertEquals(3, module.natives().size());
			assertFalse(module.relativeJarPath().toString().contains("natives-"));
			assertTrue(module.natives().stream().noneMatch(n -> n.relativeJarPath().toString().contains("3.2.3")));
		}
		assertEquals("0.0.0+unknown", modules.get("lwjgl-nfd").version().toString());
	}

	@Test void selectedLocalVersionSuppliesBaseAndMatchingNativeClassifiers() throws Exception {
		GradleProject gproject = project();
		WWProjectContext context = gproject.getContext();
		Project project = gproject.getProject();
		for (String version : new String[] {"3.2.3", "3.3.1"}) {
			jar(context, "lwjgl-" + version + ".jar");
			jar(context, "lwjgl-" + version + "-natives-linux.jar");
			jar(context, "lwjgl-" + version + "-natives-windows.jar");
		}
		configure(context);
		var artifacts = project.getConfigurations().getByName("compileClasspath").getResolvedConfiguration().getResolvedArtifacts();
		assertEquals(3, artifacts.size());
		assertTrue(artifacts.stream().allMatch(a -> a.getModuleVersion().getId().getVersion().equals("3.3.1")));
		assertEquals(Set.of("base", "natives-linux", "natives-windows"), artifacts.stream()
			.map(a -> a.getClassifier() == null ? "base" : a.getClassifier()).collect(Collectors.toSet()));
		project.getPlugins().apply("eclipse");
		var eclipse = project.getExtensions().getByType(EclipseModel.class);
		var entries = eclipse.getClasspath().resolveDependencies();
		assertEquals(2, entries.stream().filter(e -> e instanceof Library)
			.filter(e -> ((Library)e).getPath().contains("natives-")).count());
		String xml = Files.readString(temporary.resolve("build/ivy/org.lwjgl/lwjgl/ivy-3.3.1.xml"));
		assertTrue(xml.contains("m:classifier=\"natives-linux\""));
	}

	@Test void mavenOverrideUsesNativesOfTheResolvedVersion() throws Exception {
		GradleProject gproject = project();
		WWProjectContext context = gproject.getContext();
		Project project = gproject.getProject();
		jar(context, "lwjgl-3.3.1.jar");
		jar(context, "lwjgl-3.3.1-natives-linux.jar");
		Path module = temporary.resolve("maven/org/lwjgl/lwjgl/3.3.2");
		Files.createDirectories(module);
		Files.writeString(module.resolve("lwjgl-3.3.2.pom"), "<project><modelVersion>4.0.0</modelVersion><groupId>org.lwjgl</groupId><artifactId>lwjgl</artifactId><version>3.3.2</version></project>");
		Files.copy(
		    libDir(context).resolve("lwjgl-3.3.1.jar"),
		    module.resolve("lwjgl-3.3.2.jar")
		);

		Files.copy(
		    libDir(context).resolve("lwjgl-3.3.1-natives-linux.jar"),
		    module.resolve("lwjgl-3.3.2-natives-linux.jar")
		);
		configure(context);
		// Use only local repositories, so this fixture cannot contact Maven Central.
		project.getRepositories().removeIf(repo -> !(repo instanceof IvyArtifactRepository));
		project.getRepositories().maven(repo -> repo.setUrl(temporary.resolve("maven").toUri()));
		project.getDependencies().add("implementation", "org.lwjgl:lwjgl:3.3.2");
		var artifacts = project.getConfigurations().getByName("compileClasspath").getResolvedConfiguration().getResolvedArtifacts();
		assertEquals(2, artifacts.size());
		assertTrue(artifacts.stream().allMatch(a -> a.getModuleVersion().getId().getVersion().equals("3.3.2")));
		assertTrue(artifacts.stream().anyMatch(a -> "natives-linux".equals(a.getClassifier())));
	}

	@Test void modulesWithoutNativesKeepTheirExistingBehavior() throws Exception {
		GradleProject gproject = project();
		WWProjectContext context = gproject.getContext();
		Project project = gproject.getProject();
		jar(context, "commons-io-2.21.0.jar");
		assertTrue(scan(context).get("commons-io-2.21.0").natives().isEmpty());
		configure(context);
		assertEquals(1, project.getProject().getConfigurations().getByName("compileClasspath").getResolvedConfiguration().getResolvedArtifacts().size());
	}
}

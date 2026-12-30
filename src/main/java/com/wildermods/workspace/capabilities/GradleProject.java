package com.wildermods.workspace.capabilities;

import java.nio.file.Path;

import org.gradle.api.Project;

import com.wildermods.workspace.WWProjectContext;

public class GradleProject implements GameProject {

	private final Project project;
	private final WWProjectContext context;
	
	public GradleProject(WWProjectContext context) {
		this.project = context.getProject();
		this.context = context;
	}
	
	public Project getProject() {
		return project;
	}
	
	@Override
	public WWProjectContext getContext() {
		return context;
	}

	@Override
	public Path getRootDir() {
		return project.getRootDir().toPath();
	}

	@Override
	public void trace(String message) {
		project.getLogger().trace(message);
	}

	@Override
	public void debug(String message) {
		project.getLogger().debug(message);
	}

	@Override
	public void info(String message) {
		project.getLogger().info(message);
	}

	@Override
	public void warn(String message) {
		project.getLogger().warn(message);
	}

	@Override
	public void error(String message) {
		project.getLogger().error(message);
	}
	
	@Override
	public void fatal(String message) {
		error(message);
	}

	@Override
	public void trace(Throwable t, String message) {
		project.getLogger().trace(message, t);
	}

	@Override
	public void debug(Throwable t, String message) {
		project.getLogger().debug(message, t);
	}

	@Override
	public void info(Throwable t, String message) {
		project.getLogger().info(message, t);
	}

	@Override
	public void warn(Throwable t, String message) {
		project.getLogger().warn(message, t);
	}

	@Override
	public void error(Throwable t, String message) {
		project.getLogger().error(message, t);
	}
	
	@Override
	public void fatal(Throwable t, String message) {
		error(t, message);
	}
	
}

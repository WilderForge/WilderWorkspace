package com.wildermods.workspace.tasks;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;

import javax.inject.Inject;

import org.apache.commons.io.file.PathUtils;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.TaskAction;
import org.gradle.work.DisableCachingByDefault;

import com.wildermods.workspace.WWProjectContext;
import com.wildermods.workspace.util.FileHelper.IgnoreSymbolicVisitor;

/**
 * Task to clear the  workspace.
 * <p>
 * This task deletes the specified directories for dependencies and decompiled sources. By defualt, the entirety of './bin'
 * </p>
 */
@DisableCachingByDefault(because = "This task is a one time workspace setup task and should not be cached")
public class ClearLocalRuntimeTask extends WWTask {

	@Input
	private String destDir = getContext().getWWExtension().getGameDestDir();
	
	@Input
	//Note: This is the decomp OUTPUT dir. the decompDir in the extension is the input.
	private String decompDir = Path.of(destDir).resolve("decomp").toString();
	
	@Inject
	public ClearLocalRuntimeTask(WWProjectContext context) {
		super(context);
	}
	
	@TaskAction
	public void clearDependencies() throws IOException {
		final Path decompDir = Path.of(this.decompDir).toAbsolutePath().normalize();
		final Path destDir = Path.of(this.destDir).toAbsolutePath().normalize();
		
		delete(decompDir);
		delete(destDir);
	}
	
	private void delete(Path path) throws IOException {
		if(Files.exists(path)) {
			Files.walkFileTree(path, new IgnoreSymbolicVisitor<Path>() {
				@Override
				public FileVisitResult preVisitDirectory(Path path, BasicFileAttributes attrs) {
					try {
						FileVisitResult supResult = super.preVisitDirectory(path, attrs);
						switch(supResult) {
							case CONTINUE:
								PathUtils.delete(path);
								return FileVisitResult.SKIP_SUBTREE; //no more subtree if it's been deleted
							default:
								return supResult;
						}
					}
					catch(IOException e) {
						throw new RuntimeException(e);
					}
				}
			});
		}
	}
	
	public String getDestDir() {
		return destDir;
	}

	public String getDecompDir() {
		return decompDir;
	}

	public void setDecompDir(String decompDir) {
		this.decompDir = decompDir;
	}

	public void setDestDir(String destDir) {
		this.destDir = destDir;
	}
	
}

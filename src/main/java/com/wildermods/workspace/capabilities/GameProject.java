package com.wildermods.workspace.capabilities;

import java.nio.file.Path;
import java.util.Objects;

import javax.annotation.Nullable;

import com.wildermods.workspace.WWProjectContext;

public interface GameProject {
	public default Path getRootDir() {
		return Objects.requireNonNull(getContext()).getProject().getRootDir().toPath().toAbsolutePath().normalize();
	}
	public default Path getGameDir() {
		WWProjectContext context = Objects.requireNonNull(getContext());
		
		return context.getProject().file(context.getWWExtension().getGameDestDir()).toPath().toAbsolutePath().normalize();
	}
	public default @Nullable WWProjectContext getContext() {
		return null;
	}
	public void trace(String message);
	public void debug(String message);
	public void info(String message);
	public void warn(String message);
	public void error(String message);
	public void fatal(String message);
	public void trace(Throwable t, String message);
	public void debug(Throwable t, String message);
	public void info(Throwable t, String message);
	public void warn(Throwable t, String message);
	public void error(Throwable t, String message);
	public void fatal(Throwable t, String message);
}

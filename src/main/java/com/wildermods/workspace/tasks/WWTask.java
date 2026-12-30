package com.wildermods.workspace.tasks;

import javax.inject.Inject;

import org.gradle.api.DefaultTask;
import org.gradle.api.tasks.Internal;

import com.wildermods.workspace.WWProjectContext;
import com.wildermods.workspace.WilderWorkspaceExtension;

public class WWTask extends DefaultTask {

	private final WWProjectContext context;
	
	@Inject
	public WWTask(WWProjectContext context) {
		this.context = context;
	}
	
	@Internal
	public WWProjectContext getContext() {
		return context;
	}
	
	@Internal
	public WilderWorkspaceExtension getExtension() {
		return getContext().getWWExtension();
	}
	
}

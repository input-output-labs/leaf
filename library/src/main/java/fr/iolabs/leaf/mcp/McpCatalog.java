package fr.iolabs.leaf.mcp;

import java.util.ArrayList;
import java.util.List;

public class McpCatalog {

	private final List<McpEntry> tools = new ArrayList<>();
	private final List<McpEntry> resources = new ArrayList<>();

	public List<McpEntry> getTools() {
		return tools;
	}

	public List<McpEntry> getResources() {
		return resources;
	}
}

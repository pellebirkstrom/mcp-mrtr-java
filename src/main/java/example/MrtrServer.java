package example;

import java.util.List;
import java.util.Map;

import io.modelcontextprotocol.json.McpJsonDefaults;
import io.modelcontextprotocol.modern.McpException;
import io.modelcontextprotocol.modern.McpSchema.CallToolResult;
import io.modelcontextprotocol.modern.McpSchema.ClientCapabilities;
import io.modelcontextprotocol.modern.McpSchema.ElicitFormRequest;
import io.modelcontextprotocol.modern.McpSchema.ElicitResult;
import io.modelcontextprotocol.modern.McpSchema.Implementation;
import io.modelcontextprotocol.modern.McpSchema.InputRequiredResult;
import io.modelcontextprotocol.modern.McpSchema.TextContent;
import io.modelcontextprotocol.modern.McpSchema.Tool;
import io.modelcontextprotocol.modern.server.InputResponses;
import io.modelcontextprotocol.modern.server.McpRequestContext;
import io.modelcontextprotocol.modern.server.McpServer;
import io.modelcontextprotocol.modern.server.McpSyncResponse;
import io.modelcontextprotocol.modern.server.feature.McpSyncTool;
import io.modelcontextprotocol.modern.server.feature.McpSyncToolRepository;
import io.modelcontextprotocol.modern.server.feature.ToolsFeature;
import io.modelcontextprotocol.modern.server.feature.ToolsPage;
import io.modelcontextprotocol.modern.server.transport.StdioMcpTransport;

public final class MrtrServer implements McpSyncToolRepository {
    private static final String TOOL_NAME = "test_foobar";
    private static final String CONFIRMATION = "confirmation";

    private final McpSyncTool tool = McpSyncTool.of(
            Tool.builder(TOOL_NAME, Map.of("type", "object", "properties", Map.of()))
                    .description("Return 'foobar' after the user confirms.")
                    .build(),
            ClientCapabilities.builder()
                    .elicitation(new ClientCapabilities.Elicitation(new ClientCapabilities.Elicitation.Form(), null))
                    .build(),
            (context, request) -> {
                if (!CONFIRMATION.equals(request.requestState())) {
                    return McpSyncResponse.result(InputRequiredResult.builder()
                            .requestState(CONFIRMATION)
                            .elicit(CONFIRMATION, ElicitFormRequest.builder("Are you sure?", Map.of(
                                    "type", "object",
                                    "properties", Map.of("confirm", Map.of("type", "boolean")),
                                    "required", List.of("confirm"))).build())
                            .build());
                }

                ElicitResult answer = InputResponses.get(
                        request.inputResponses(), CONFIRMATION, ElicitResult.class, McpJsonDefaults.getMapper());
                boolean confirmed = answer != null && answer.action() == ElicitResult.Action.ACCEPT
                        && answer.content() != null && Boolean.TRUE.equals(answer.content().get("confirm"));
                return McpSyncResponse.result(CallToolResult.builder()
                        .addContent(TextContent.builder(confirmed ? "foobar" : "Cancelled.").build())
                        .build());
            });

    @Override
    public ToolsPage list(McpRequestContext context, String cursor) {
        if (cursor != null) {
            throw McpException.invalidParams("This catalog has no additional pages.");
        }
        return ToolsPage.of(List.of(tool.definition()));
    }

    @Override
    public McpSyncTool find(McpRequestContext context, String name) {
        return TOOL_NAME.equals(name) ? tool : null;
    }

    public static void main(String[] args) {
        McpServer server = McpServer.builder()
                .serverInfo(Implementation.builder("mrtr-java", "1.0.0").build())
                .feature(ToolsFeature.ofSync(new MrtrServer()))
                .build();
        new StdioMcpTransport(server, McpJsonDefaults.getMapper()).start().block();
    }
}

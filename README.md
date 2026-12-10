# Java MCP confirmation demo

A stateless stdio server using the official MCP Java SDK 2.2.0 and MCP 2026-07-28. Its only tool, `test_foobar`, asks **Are you sure?** through Multi Round-Trip Requests (MRTR).

## Build and run with Codex

Install Java 17 or newer and Maven, then run these commands from the repository root:

```sh
mvn -q package
codex mcp add mrtr_java -- "$(command -v java)" -jar "$PWD/target/mcp-mrtr-demo.jar"
codex --enable mcp_2026_07_28
```

If your system's Java launcher needs environment variables to find the JDK, use the absolute path to the JDK's `bin/java` in the registration command.

In the interactive Codex session, ask **Call `test_foobar` from `mrtr_java`.** Set `confirm` to true and submit to get `foobar`. A false answer, decline, or cancellation returns `Cancelled.`

## How it works

The first tool call returns an `InputRequiredResult` containing an elicitation form and a continuation marker. The SDK seals the marker and sends it as `requestState`. The client shows the form and retries the tool call with the echoed token and the answer in `inputResponses`. The server verifies the token and checks for explicit confirmation. It keeps no pending confirmation records.

See the [official Java SDK documentation](https://java.sdk.modelcontextprotocol.io/2.2.0/server-modern/#multi-round-trip-requests).

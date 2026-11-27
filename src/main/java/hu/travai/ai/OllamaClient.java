
package hu.travai.ai;

import hu.travai.config.AIConfig;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class OllamaClient implements AIProvider {

    private final String baseUrl;
    private final String modelName;

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public OllamaClient() {

        this(
                AIConfig.BASE_URL,
                AIConfig.MODEL_NAME
        );
    }

    public OllamaClient(
            String baseUrl,
            String modelName
    ) {

        this.baseUrl =
                baseUrl.replaceAll("/+$", "");

        this.modelName = modelName;

        this.objectMapper = new ObjectMapper();

        this.httpClient = HttpClient.newBuilder()

                .connectTimeout(
                        Duration.ofSeconds(
                                AIConfig.CONNECT_TIMEOUT_SECONDS
                        )
                )

                .build();
    }

    @Override
    public boolean isAvailable() {

        try {

            HttpRequest request =
                    HttpRequest.newBuilder()

                            .uri(
                                    URI.create(
                                            baseUrl + "/api/tags"
                                    )
                            )

                            .timeout(Duration.ofSeconds(5))

                            .GET()

                            .build();

            HttpResponse<String> response =
                    httpClient.send(
                            request,
                            HttpResponse.BodyHandlers.ofString()
                    );

            if (response.statusCode() != 200) {
                return false;
            }

            JsonNode models =
                    objectMapper.readTree(
                            response.body()
                    ).path("models");

            for (JsonNode model : models) {

                if (modelName.equals(
                        model.path("name").asText()
                )) {

                    return true;
                }
            }

            return false;

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            return false;

        } catch (IOException e) {

            return false;
        }
    }

    @Override
    public String generate(
            String prompt,
            boolean jsonMode
    ) throws IOException, InterruptedException {

        ObjectNode body =
                objectMapper.createObjectNode();

        body.put("model", modelName);
        body.put("prompt", prompt);
        body.put("stream", false);


        if (jsonMode) {

            ObjectNode schema = objectMapper.createObjectNode();

            schema.put("type", "object");

            ObjectNode properties =
                    schema.putObject("properties");

            ObjectNode preferences =
                    properties.putObject("preferences");

            preferences.put("type", "object");

            ObjectNode weightSchema =
                    preferences.putObject("additionalProperties");

            weightSchema.put("type", "number");
            weightSchema.put("minimum", 0.0);
            weightSchema.put("maximum", 1.0);

            schema.putArray("required")
                    .add("preferences");

            schema.put("additionalProperties", false);

            body.set("format", schema);
        }

        ObjectNode options =
                body.putObject("options");

        options.put(
                "temperature",
                jsonMode ? 0.0 : 0.3
        );

        options.put("num_predict", 1024);

        HttpRequest request =
                HttpRequest.newBuilder()

                        .uri(
                                URI.create(
                                        baseUrl + "/api/generate"
                                )
                        )

                        .timeout(
                                Duration.ofSeconds(
                                        AIConfig.REQUEST_TIMEOUT_SECONDS
                                )
                        )

                        .header(
                                "Content-Type",
                                "application/json"
                        )

                        .POST(
                                HttpRequest.BodyPublishers.ofString(
                                        objectMapper
                                                .writeValueAsString(body)
                                )
                        )

                        .build();

        HttpResponse<String> response =
                httpClient.send(
                        request,
                        HttpResponse.BodyHandlers.ofString()
                );

        if (response.statusCode() != 200) {

            throw new IOException(
                    "Ollama returned HTTP status "
                            + response.statusCode()
            );
        }

        JsonNode result =
                objectMapper.readTree(
                        response.body()
                );

        String generatedText =
                result.path("response").asText("");

        if (!result.path("done").asBoolean()
                || "length".equals(
                result.path("done_reason").asText()
        )) {

            throw new IOException(
                    "AI response is incomplete."
            );
        }

        if (generatedText.isBlank()) {

            throw new IOException(
                    "Empty AI response."
            );
        }

        return generatedText.trim();
    }

    @Override
    public String getModelName() {
        return modelName;
    }
}

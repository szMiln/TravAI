
package hu.travai.config;

public final class AIConfig {

    public static final String BASE_URL =
            "http://localhost:11434";

    public static final String MODEL_NAME =
            "qwen2.5:7b";

    public static final int CONNECT_TIMEOUT_SECONDS = 5;

    public static final int REQUEST_TIMEOUT_SECONDS = 180;

    private AIConfig() {
    }
}

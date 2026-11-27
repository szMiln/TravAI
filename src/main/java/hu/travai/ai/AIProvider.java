
package hu.travai.ai;

import java.io.IOException;

public interface AIProvider {

    boolean isAvailable();

    String generate(
            String prompt,
            boolean jsonMode
    ) throws IOException, InterruptedException;

    String getModelName();
}

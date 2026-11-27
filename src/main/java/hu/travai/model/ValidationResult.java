
package hu.travai.model;

import java.util.List;

public record ValidationResult(
        List<String> errors
) {

    public ValidationResult {
        errors = List.copyOf(errors);
    }

    public boolean isValid() {
        return errors.isEmpty();
    }

    public String getErrorMessage() {

        return String.join(
                System.lineSeparator(),
                errors
        );
    }

    public int getErrorCount() {
        return errors.size();
    }
}

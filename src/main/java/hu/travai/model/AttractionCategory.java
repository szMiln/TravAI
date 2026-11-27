
package hu.travai.model;

public record AttractionCategory(
        long id,
        String name
) {

    @Override
    public String toString() {
        return name;
    }
}

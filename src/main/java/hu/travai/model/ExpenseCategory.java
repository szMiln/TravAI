package hu.travai.model;

public record ExpenseCategory(
        long id,
        String name
) {

    @Override
    public String toString() {
        return name;
    }
}
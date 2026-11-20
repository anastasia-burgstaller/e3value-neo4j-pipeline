package e3value.model;

import java.util.List;

public record IndividualType (
    String type,
    String originalType,
    List<Individual> individuals
) {
}

package modeltoolkit.standardized;

import java.util.List;

public record IndividualType (
    String type,
    String originalType,
    List<Individual> individuals
) {
}

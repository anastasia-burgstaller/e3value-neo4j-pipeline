package modeltoolkit.standardized;

public record StandardizedJsonModel(
    String language,
    String languageVersion,
    String metaModelVersion,
    ModelData modelData
) {
}

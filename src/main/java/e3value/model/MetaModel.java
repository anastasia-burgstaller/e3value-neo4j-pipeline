package e3value.model;

public record MetaModel(
    String language,
    String languageVersion,
    String metaModelVersion,
    Model model
) {
}

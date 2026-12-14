package modeltoolkit.archimate.converter;

import modeltoolkit.archimate.jaxb.v31.LangStringType;
import modeltoolkit.archimate.jaxb.v31.PreservedLangStringType;

import java.util.List;

/**
 * Helper class that assists with multilingual string object handling.
 */
public class LangStringUtils {

    private LangStringUtils() {}

    /**
     * Scans the list of available names to find the one matching the given preferred language.
     * If no match is found, returns the first entry of the list. An empty list returns null.
     *
     * @param candidates The available language:value pairs
     * @param preferredLang The preferred language
     * @return The value that matches the given preferredLanguage, if found. Else, the first value of the list.
     */
    public static String resolvePreferredName(List<LangStringType> candidates, String preferredLang) {
        if (candidates == null || candidates.isEmpty()) {
            return null;
        }

        // Look for an entry matching the preferred language
        for (LangStringType candidate : candidates) {
            if (preferredLang.equals(candidate.getLang())) {
                return candidate.getValue();
            }
        }

        // No match found — fall back to the first entry in the list
        return candidates.getFirst().getValue();
    }

    /**
     * Scans the list of available Values to find the one matching the given preferred language.
     * If no match is found, returns the first entry of the list. An empty list returns null.
     *
     * @param candidates The available language:value pairs
     * @param preferredLang The preferred language
     * @return The value that matches the given preferredLanguage, if found. Else, the first value of the list.
     */
    public static String resolvePreferredValue(List<LangStringType> candidates, String preferredLang) {
        // identical logic to resolvePreferredName
        return resolvePreferredName(candidates, preferredLang);
    }

    /**
     * Scans the list of available Documentations to find the one matching the given preferred language.
     * If no match is found, returns the first entry of the list. An empty list returns null. Preserves whitespaces.
     *
     * @param candidates The available language:value pairs
     * @param preferredLang The preferred language
     * @return The value that matches the given preferredLanguage, if found. Else, the first value of the list.
     */
    public static String resolvePreferredDocumentation(List<PreservedLangStringType> candidates, String preferredLang) {
        if (candidates == null || candidates.isEmpty()) {
            return null;
        }

        for (PreservedLangStringType candidate : candidates) {
            if (preferredLang.equals(candidate.getLang())) {
                if(candidate.getValue().isBlank()) { return null; }
                return candidate.getValue();
            }
        }

        if (candidates.getFirst().getValue().isBlank()) { return null; }
        return candidates.getFirst().getValue();
    }

}

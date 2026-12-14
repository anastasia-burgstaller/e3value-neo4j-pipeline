package modeltoolkit.archimate.enums;

/**
 * ArchiMate model versions recognized from an exchange file's schemaLocation.
 */
public enum ModelVersion {
  V3_0("3.0"),
  V3_1("3.1"),
  /** Returned when the version cannot be determined, e.g. schemaLocation is missing or unparseable. */
  UNKNOWN("unknown");

  private final String value;

  ModelVersion(String value) {
    this.value = value;
  }

  /**
   * Resolves a ModelVersion from its string representation (e.g. "3.0"),
   * as extracted from the schemaLocation attribute.
   *
   * @param value the version string to resolve
   * @return the matching ModelVersion, or UNKNOWN if no match is found
   */
  public static ModelVersion fromValue(String value) {
    for (ModelVersion v : values()) {
      if (v.value.equals(value)) {
        return v;
      }
    }
    return UNKNOWN;
  }

  public String getValue() {
    return value;
  }
}
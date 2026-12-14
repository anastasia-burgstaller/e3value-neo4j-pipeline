package modeltoolkit.archimate.io;

import modeltoolkit.archimate.enums.ArchiMateVersion;
import modeltoolkit.archimate.enums.ModelVersion;
import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.JAXBException;
import jakarta.xml.bind.Unmarshaller;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;
import javax.xml.stream.XMLStreamConstants;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ArchiMateXmlReader {

  private static final Logger logger = LoggerFactory.getLogger(ArchiMateXmlReader.class);

  /**
   * Result of unmarshalling an ArchiMate exchange file.
   *
   * @param jaxbModel the unmarshalled JAXB object
   * @param version   the ArchiMate model version (e.g. "3.0", "3.1"),
   *                  extracted separately since JAXB does not expose it
   */
  public record UnmarshalResult(Object jaxbModel, ModelVersion version) {}

  /**
   * Small holder for the two pieces of header info we can only get
   * via StAX, before JAXB unmarshalling discards them.
   */
  public record ModelHeader(String namespace, String schemaLocation) {}

  // Matches the version segment in an ArchiMate schemaLocation path, e.g. ".../archimate/3.1/..."
  private static final Pattern VERSION_PATTERN = Pattern.compile("/archimate/(\\d+\\.\\d+)/");

  /**
   * Cache of JAXBContext instances keyed by package name. JAXBContext creation
   * is expensive and the instances are thread-safe, so they are created once
   * per package and reused across all unmarshal calls.
   */
  private static final Map<String, JAXBContext> CONTEXT_CACHE = new ConcurrentHashMap<>();

  /**
   * Returns the cached JAXBContext for the given package, creating and caching
   * it on first use.
   */
  private static JAXBContext getContext(String jaxbPackage) throws JAXBException {
    JAXBContext context = CONTEXT_CACHE.get(jaxbPackage);
    if (context == null) {
      context = JAXBContext.newInstance(jaxbPackage);
      CONTEXT_CACHE.put(jaxbPackage, context);
    }
    return context;
  }

  /**
   * Unmarshals the given ArchiMate exchange XML file into a JAXB object,
   * along with the detected ArchiMate model version.
   *
   * @param xmlFile the ArchiMate exchange file to unmarshal
   * @return the unmarshalled JAXB object and its detected model version
   * @throws JAXBException     if unmarshalling fails
   * @throws XMLStreamException if the XML cannot be parsed
   * @throws IOException       if the file cannot be read
   */
  public static UnmarshalResult unmarshal(File xmlFile) throws JAXBException, XMLStreamException, IOException {

    logger.info("Start Unmarshing XML file {}", xmlFile.getAbsolutePath());

    ModelHeader header = peekModelHeader(xmlFile);
    ArchiMateVersion version = ArchiMateVersion.fromNamespace(header.namespace);
    ModelVersion modelVersion = resolveVersion(header);

    JAXBContext context = getContext(version.getJaxbPackage());

    Unmarshaller unmarshaller = context.createUnmarshaller();
    try (InputStream in = new FileInputStream(xmlFile)) {
      XMLStreamReader reader = createSecureFactory().createXMLStreamReader(in);
      try {
        Object jaxbModel = unmarshaller.unmarshal(reader);
        return new UnmarshalResult(jaxbModel, modelVersion);
      } finally {
        logger.info("Finished unmarshalling XML file");
        reader.close();
      }
    }
  }

  /**
   * Peeks the root element's namespace and schemaLocation without unmarshalling
   * the full document. Currently supports ArchiMate 3.0 and 3.1 exchange files only.
   *
   * @param xmlFile the XML file to inspect
   * @return the detected namespace and schemaLocation
   * @throws XMLStreamException if the XML cannot be parsed
   * @throws IOException        if the file cannot be read
   * @throws IllegalArgumentException if the file has no root element
   */
  public static ModelHeader peekModelHeader(File xmlFile) throws XMLStreamException, IOException {
    // Uses StAX to read only the root element's attributes, rather than fully
    // unmarshalling the document, since JAXB discards namespace/schemaLocation
    // info once binding is complete.

    XMLInputFactory factory = createSecureFactory();

    try (InputStream in = new FileInputStream(xmlFile)) {
      XMLStreamReader reader = factory.createXMLStreamReader(in);
      try {
        if (reader.nextTag() == XMLStreamConstants.START_ELEMENT) {
          String namespace = reader.getNamespaceURI();
          String schemaLocation = reader.getAttributeValue(
              "http://www.w3.org/2001/XMLSchema-instance", "schemaLocation");
          return new ModelHeader(namespace, schemaLocation);
        }
      } finally {
        logger.debug("XML namespace: {}", reader.getNamespaceURI());
        reader.close();
      }
    }
    throw new IllegalArgumentException("No root element found in " + xmlFile);
  }

  /**
   * Creates a Factory that is not vulnerable to XML Eternal Entity attacks.
   * This prevents malicious xml files to read local files or make network calls.
   */
  private static XMLInputFactory createSecureFactory() {
    XMLInputFactory factory = XMLInputFactory.newInstance();
    factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
    factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);

    return  factory;
  }

  /**
   * Extracts the ArchiMate model version from the header's schemaLocation
   * attribute, since the namespace URI alone cannot distinguish 3.0 from 3.1.
   *
   * @param header header info peeked from the XML file
   * @return the extracted version number (e.g. "3.0", "3.1"), or "unknown" if
   *         schemaLocation is absent or no ArchiMate version segment is found
   */
  private static ModelVersion resolveVersion(ModelHeader header) {
    if (header.schemaLocation() != null) {
      String[] tokens = header.schemaLocation().trim().split("\\s+");
            /*
            schemaLocation is a whitespace-separated list of (namespace, location)
            pairs. Other modelling tools may add their own namespace pairs (e.g.
            Dublin Core metadata), so we filter for the ArchiMate namespace
            specifically rather than assuming it's the first pair.
            */
      for (int i = 0; i + 1 < tokens.length; i += 2) {
        String pairedNamespace = tokens[i];
        String location = tokens[i + 1];
        if (pairedNamespace.startsWith("http://www.opengroup.org/xsd/archimate/")) {
          Matcher matcher = VERSION_PATTERN.matcher(location);
          if (matcher.find()) {
            logger.debug("Archimate source version: {}", matcher.group(1));
            return ModelVersion.fromValue(matcher.group(1));
          }
        }
      }
      logger.warn("schemaLocation present but no ArchiMate version segment matched: {}", header.schemaLocation());
    }
    logger.warn(
        "No schemaLocation found; namespace alone cannot distinguish 3.0/3.1, falling back to UNKNOWN for {}",
        header.namespace()
    );
    return ModelVersion.UNKNOWN;
  }

}
package org.cip4.schema.xjdf

import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.w3c.dom.Node
import org.xml.sax.SAXException

import javax.xml.XMLConstants
import javax.xml.transform.stream.StreamSource
import javax.xml.validation.Schema
import javax.xml.validation.SchemaFactory
import java.nio.file.Files
import java.nio.file.Paths

import static org.junit.jupiter.api.Assertions.assertThrows

class InlineProofItemTypeTest {

    private static final String NS = "http://www.CIP4.org/JDFSchema_2_0"
    private static Schema schema
    private XsdReader xsdReader

    @BeforeAll
    static void setUpSchema() {
        SchemaFactory factory = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI)
        Files.newInputStream(Paths.get("xjdf.xsd")).withCloseable { inputStream ->
            schema = factory.newSchema(new StreamSource(inputStream))
        }
    }

    @BeforeEach
    void setUp() throws Exception {
        xsdReader = new XsdReader()
    }

    @Test
    void proofItemUsesInlineComplexType() throws Exception {
        List<Node> proofItemElements = xsdReader.evaluateNodeList(
            "/xs:schema/xs:element[@name='ProofItem' and not(@type) and xs:complexType]"
        )

        Assertions.assertEquals(
            1,
            proofItemElements.size(),
            "ProofItem must keep a global element declaration with an inline complexType."
        )
    }

    @Test
    void noGlobalProofItemNamedComplexType() throws Exception {
        List<Node> proofItemTypes = xsdReader.evaluateNodeList(
            "/xs:schema/xs:complexType[@name='ProofItem']"
        )

        Assertions.assertEquals(
            0,
            proofItemTypes.size(),
            "ProofItem must not define a standalone named complexType."
        )
    }

    @Test
    void proofItemInlineTypeStillValidatesRepresentativeContentAndRejectsInvalidContent() {
        assertValid(
            "<ProofItem xmlns='${NS}' ID='proof1' Amount='2' ColorType='MatchedColor' Contract='true' HalfTone='false' PageIndex='0 3' ProofTarget='https://example.com/proof'>" +
                "<FileSpec URL='https://example.com/target.pdf' MimeType='application/pdf'/>" +
            "</ProofItem>"
        )

        assertInvalid(
            "<ProofItem xmlns='${NS}' ColorType='Unknown'/>"
        )

        assertInvalid(
            "<ProofItem xmlns='${NS}' Amount='two'/>"
        )

        assertInvalid(
            "<ProofItem xmlns='${NS}' PageIndex='1'/>"
        )

        assertInvalid(
            "<ProofItem xmlns='${NS}'>" +
                "<FileSpec URL='https://example.com/a.pdf'/>" +
                "<FileSpec URL='https://example.com/b.pdf'/>" +
            "</ProofItem>"
        )
    }

    private static void assertValid(String xml) {
        schema.newValidator().validate(new StreamSource(new StringReader(xml)))
    }

    private static void assertInvalid(String xml) {
        assertThrows(SAXException.class) {
            schema.newValidator().validate(new StreamSource(new StringReader(xml)))
        }
    }
}

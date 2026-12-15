package org.cip4.schema.xjdf

import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Disabled
import org.junit.jupiter.api.Test;
import org.w3c.dom.Node

import static org.cip4.schema.xjdf.Assert.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SignalAlignedToAuditTest {

    private XsdReader xsdReader;
    private final List<String> signalOnlyAttributes = Arrays.asList("ChannelMode");

    @BeforeEach
    void setUp() throws Exception {
        xsdReader = new XsdReader();
    }

    @Test
    void signalNotificationAndAuditNotificationAreAligned() throws Exception {
        Collection<Node> signalProperties = removeSignalOnlyAttributes(
            xsdReader.complexTypeProperties("SignalNotification")
        );
        Collection<Node> auditProperties = xsdReader.complexTypeProperties("AuditNotification");

        assertTrue(signalProperties.size() > 0);
        assertNodeCollectionEquals(signalProperties, auditProperties);
    }

    @Test
    @Disabled("XJDF-1020")
    void signalResourceAndAuditResourceAreAligned() throws Exception {
        Collection<Node> signalResourceProperties = removeSignalOnlyAttributes(
            xsdReader.complexTypeProperties("SignalResource")
        );
        Collection<Node> auditResourceProperties = xsdReader.complexTypeProperties("AuditResource");

        assertTrue(signalResourceProperties.size() > 0);
        assertNodeCollectionEquals(signalResourceProperties, auditResourceProperties);
    }

    @Test
    void signalStatusAndAuditStatusAreAligned() throws Exception {
        Collection<Node> signalResourceProperties = removeSignalOnlyAttributes(
            xsdReader.complexTypeProperties("SignalStatus")
        );
        signalResourceProperties = removeAttributes(
            signalResourceProperties,
            Arrays.asList("ReplaceAfter", "ReplaceBefore")
        );
        Collection<Node> auditResourceProperties = xsdReader.complexTypeProperties("AuditStatus");

        assertTrue(signalResourceProperties.size() > 0);
        assertNodeCollectionEquals(signalResourceProperties, auditResourceProperties);
    }

    @Test
    void signalStatusReplaceAttributesArePresentAndDateTime() throws Exception {
        List<Node> replaceAfterAttributes = xsdReader.evaluateNodeList(
            "//xs:complexType[@name='SignalStatus']//xs:attribute[@name='ReplaceAfter']"
        );
        List<Node> replaceBeforeAttributes = xsdReader.evaluateNodeList(
            "//xs:complexType[@name='SignalStatus']//xs:attribute[@name='ReplaceBefore']"
        );

        assertEquals(1, replaceAfterAttributes.size());
        assertEquals(1, replaceBeforeAttributes.size());
        assertEquals("xs:dateTime", replaceAfterAttributes.get(0).getAttributes().getNamedItem("type").getNodeValue());
        assertEquals("xs:dateTime", replaceBeforeAttributes.get(0).getAttributes().getNamedItem("type").getNodeValue());
    }

    private Collection<Node> removeSignalOnlyAttributes(Collection<Node> nodes) {
        return removeAttributes(nodes, signalOnlyAttributes);
    }

    private Collection<Node> removeAttributes(Collection<Node> nodes, Collection<String> attributeNames) {
        for (Iterator<Node> iterator = nodes.iterator(); iterator.hasNext(); ) {
            Node node = iterator.next();
            if (node.getLocalName().equals("attribute") &&
                attributeNames.contains(node.getAttributes().getNamedItem("name").getNodeValue())) {
                iterator.remove();
            }
        }
        return nodes;
    }

}

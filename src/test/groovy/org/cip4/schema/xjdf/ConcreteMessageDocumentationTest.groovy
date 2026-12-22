package org.cip4.schema.xjdf

import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.w3c.dom.Node
import org.w3c.dom.NodeList
import java.util.Locale

class ConcreteMessageDocumentationTest {

    private XsdReader xsdReader

    @BeforeEach
    void setUp() throws Exception {
        xsdReader = new XsdReader()
    }

    @Test
    void allConcreteMessagesAreEnumeratedViaSubstitutionGroups() throws Exception {
        List<Node> command = concreteMessages("Command")
        List<Node> query = concreteMessages("Query")
        List<Node> response = concreteMessages("Response")
        List<Node> signal = concreteMessages("Signal")

        Assertions.assertFalse(command.isEmpty(), "No concrete Command messages found.")
        Assertions.assertFalse(query.isEmpty(), "No concrete Query messages found.")
        Assertions.assertFalse(response.isEmpty(), "No concrete Response messages found.")
        Assertions.assertFalse(signal.isEmpty(), "No concrete Signal messages found.")

        Set<String> allNames = new HashSet<>()
        allNames.addAll(namesOf(command))
        allNames.addAll(namesOf(query))
        allNames.addAll(namesOf(response))
        allNames.addAll(namesOf(signal))
        Assertions.assertEquals(
            command.size() + query.size() + response.size() + signal.size(),
            allNames.size(),
            "Concrete message names should be unique across message families."
        )
    }

    @Test
    void allConcreteMessagesHaveSpecificDocumentationOnElementAndType() throws Exception {
        List<Node> messages = xsdReader.evaluateNodeList(
            "//xs:element[" +
                "(@substitutionGroup='Command' or @substitutionGroup='Query' or @substitutionGroup='Response' or @substitutionGroup='Signal')" +
                " and not(@name='Command' or @name='Query' or @name='Response' or @name='Signal')" +
            "]"
        )

        for (Node messageNode : messages) {
            String messageName = messageNode.getAttributes().getNamedItem("name").getNodeValue()

            String elementDoc = documentationOf(messageNode)
            Assertions.assertFalse(isGenericMessageProse(elementDoc), "Element documentation is generic for ${messageName}.")
            Assertions.assertFalse(hasOwnerMismatch(messageNode, elementDoc), "Element documentation appears mismatched for ${messageName}.")

            List<Node> typeNodes = xsdReader.evaluateNodeList("//xs:complexType[@name='${messageName}']")
            Assertions.assertEquals(1, typeNodes.size(), "Missing concrete message type for ${messageName}.")

            String typeDoc = documentationOf(typeNodes.get(0))
            Assertions.assertFalse(isGenericMessageProse(typeDoc), "Type documentation is generic for ${messageName}.")
            Assertions.assertFalse(hasOwnerMismatch(messageNode, typeDoc), "Type documentation appears mismatched for ${messageName}.")
            Assertions.assertEquals(typeDoc, elementDoc, "Element/type documentation mismatch for ${messageName}.")
        }
    }

    @Test
    void representativeMessagesUseExpectedFamilySemantics() throws Exception {
        assertContains("CommandSubmitQueueEntry", "submits")
        assertContains("CommandSubmitQueueEntry", "queue")

        assertContains("QueryKnownMessages", "supported")
        assertContains("QueryKnownMessages", "message")

        assertContains("ResponsePipeControl", "ReturnCode")
        assertContains("ResponsePipeControl", "CommandPipeControl")

        assertContains("SignalStatus", "persistent channel")
        assertContains("SignalNotification", "milestone events")
        assertContains("SignalNotification", "SHOULD NOT be sent in SignalNotification messages")
    }

    private List<Node> concreteMessages(String family) throws Exception {
        return xsdReader.evaluateNodeList(
            "//xs:element[@substitutionGroup='${family}' and not(@name='${family}')]"
        )
    }

    private String documentationOf(Node node) throws Exception {
        NodeList documentationNodes = xsdReader.evaluateNodeList("./xs:annotation/xs:documentation", node)
        Assertions.assertTrue(documentationNodes.getLength() > 0, "Missing xs:documentation for ${node.getNodeName()}.")
        String text = documentationNodes.item(0).getTextContent().replaceAll("\\s+", " ").trim()
        Assertions.assertFalse(text.isEmpty(), "Empty xs:documentation for ${node.getNodeName()}.")
        return text
    }

    private Set<String> namesOf(List<Node> nodes) {
        Set<String> names = new HashSet<>()
        for (Node node : nodes) {
            names.add(node.getAttributes().getNamedItem("name").getNodeValue())
        }
        return names
    }

    private void assertContains(String messageName, String token) throws Exception {
        Node node = xsdReader.evaluateNodeList("//xs:complexType[@name='${messageName}']").get(0)
        String text = documentationOf(node)
        Assertions.assertTrue(text.contains(token), "Expected '${token}' in documentation for ${messageName}.")
    }

    private boolean hasOwnerMismatch(Node messageNode, String documentation) {
        String messageName = messageNode.getAttributes().getNamedItem("name").getNodeValue()
        String family = messageNode.getAttributes().getNamedItem("substitutionGroup").getNodeValue()
        String normalized = documentation.toLowerCase(Locale.ROOT)

        if ("Command".equals(family)) {
            return normalized.contains("response to")
        }
        if ("Query".equals(family)) {
            return normalized.contains("response to")
        }
        if ("Response".equals(family)) {
            return !normalized.contains("response")
        }
        if ("Signal".equals(family)) {
            return normalized.contains("response to")
        }
        return messageName.isEmpty()
    }

    private static boolean isGenericMessageProse(String documentation) {
        String normalized = documentation.toLowerCase(Locale.ROOT)
        return normalized.contains("the following table describes the contents of a message") ||
            normalized.contains("a message is an abstract data type")
    }
}

/*
 * Copyright (c) 2022-2026, WSO2 Inc. (http://www.wso2.com).
 *
 * WSO2 Inc. licenses this file to you under the Apache License,
 * Version 2.0 (the "License"); you may not use this file except
 * in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied.  See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */

package org.wso2.carbon.identity.notification.sender.tenant.config.utils;

import org.apache.commons.lang.StringUtils;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.w3c.dom.Attr;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.wso2.carbon.identity.application.authentication.framework.util.FrameworkUtils;
import org.wso2.carbon.identity.configuration.mgt.core.model.Attribute;
import org.wso2.carbon.identity.configuration.mgt.core.model.Resource;
import org.wso2.carbon.identity.core.util.IdentityTenantUtil;
import org.wso2.carbon.identity.core.util.IdentityUtil;
import org.wso2.carbon.identity.notification.push.provider.PushProvider;
import org.wso2.carbon.identity.notification.push.provider.exception.PushProviderException;
import org.wso2.carbon.identity.notification.push.provider.model.PushSenderData;
import org.wso2.carbon.identity.notification.sender.tenant.config.dto.Authentication;
import org.wso2.carbon.identity.notification.sender.tenant.config.dto.EmailSenderDTO;
import org.wso2.carbon.identity.notification.sender.tenant.config.dto.PushSenderDTO;
import org.wso2.carbon.identity.notification.sender.tenant.config.dto.SMSSenderDTO;
import org.wso2.carbon.identity.notification.sender.tenant.config.exception.NotificationSenderManagementException;
import org.wso2.carbon.identity.notification.sender.tenant.config.exception.NotificationSenderManagementServerException;
import org.wso2.carbon.identity.notification.sender.tenant.config.internal.NotificationSenderTenantConfigDataHolder;
import org.wso2.carbon.identity.organization.management.service.OrganizationManager;
import org.wso2.carbon.identity.organization.management.service.exception.OrganizationManagementException;
import org.wso2.carbon.identity.secret.mgt.core.exception.SecretManagementException;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.Result;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerException;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;

import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.ACCESS_TOKEN_PROP;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.ADAPTER_PROPERTY;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.ADAPTER_PROPERTY_NAME;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.ADAPTER_TYPE_EMAIL_VALUE;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.ADAPTER_TYPE_HTTP_VALUE;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.ADAPTER_TYPE_KEY;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.API_KEY;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.API_KEY_HEADER;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.API_KEY_VALUE;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.AUTH_EXTERNAL_PROP_PREFIX;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.AUTH_INTERNAL_PROP_PREFIX;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.AUTH_TYPE_PREFIX;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.BASIC;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.BEARER;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.CLIENT_CREDENTIAL;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.CLIENT_HTTP_METHOD_PROPERTY;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.CLIENT_ID;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.CLIENT_SECRET;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.CONSTANT_HTTP_POST;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.CONSTANT_HTTP_PUT;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.CONTENT_TYPE;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.CUSTOM_MAPPING_KEY;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.DISABLE;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.EMAIL_ADDRESS_PROPERTY;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.EMAIL_ADDRESS_VALUE;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.EMAIL_INLINE_BODY;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.EMAIL_NOTIFICATION_CONFIGS;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.EMAIL_PROVIDER;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.EMAIL_PUBLISHER_TYPE;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.EMAIL_SUBJECT_PROPERTY;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.EMAIL_SUBJECT_VALUE;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.EMAIL_TYPE_PROPERTY;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.EMAIL_TYPE_VALUE;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.ENABLE;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.ErrorMessage.ERROR_CODE_ERROR_ADDING_NOTIFICATION_SENDER_SECRETS;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.ErrorMessage.ERROR_CODE_ERROR_DELETING_NOTIFICATION_SENDER_SECRETS;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.ErrorMessage.ERROR_CODE_ERROR_PROCESSING_PUSH_SENDER_PROPERTIES;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.ErrorMessage.ERROR_CODE_ERROR_UPDATING_PUSH_SENDER_PROPERTIES;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.ErrorMessage.ERROR_CODE_MATCHING_PUSH_PROVIDER_NOT_FOUND;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.FORM;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.FROM;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.HTTP_ACCESS_TOKEN_PROPERTY;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.HTTP_API_KEY_HEADER_PROPERTY;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.HTTP_API_KEY_VALUE_PROPERTY;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.HTTP_AUTH_TYPE_PROPERTY;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.HTTP_CLIENT_ID_PROPERTY;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.HTTP_CLIENT_SECRET_PROPERTY;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.HTTP_PASSWORD_PROPERTY;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.HTTP_SCOPES_PROPERTY;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.HTTP_TOKEN_ENDPOINT_PROPERTY;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.HTTP_URL_PROPERTY;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.HTTP_USERNAME_PROPERTY;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.INLINE;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.INLINE_BODY_PARAM_PREFIX;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.INLINE_BODY_PROPERTY;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.INTERNAL_PROPERTIES;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.JSON;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.KEY;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.MAPPING;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.MAPPING_TYPE_KEY;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.PASSWORD;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.PASSWORD_CREDENTIAL;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.PLACEHOLDER_IDENTIFIER;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.PROCESSING_KEY;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.PROPERTIES_TO_SKIP_AT_ADAPTER_CONFIG;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.PROPERTIES_TO_SKIP_AT_HTTP_ADAPTER_CONFIG;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.PROVIDER;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.PROVIDER_URL;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.PUBLISHER_NAME;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.PUSH_NOTIFICATION_CONFIGS;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.PUSH_PUBLISHER_TYPE;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.PUT;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.ROOT_ELEMENT;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.SCOPES;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.SECRET;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.SENDER;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.SMS_NOTIFICATION_CONFIGS;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.SMS_PROVIDER;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.SMS_PUBLISHER_TYPE;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.SMTP_AUTH_TYPE_PROPERTY;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.SMTP_CLIENT_ID_PROPERTY;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.SMTP_CLIENT_SECRET_PROPERTY;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.SMTP_FROM_PROPERTY;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.SMTP_HOST_PROPERTY;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.SMTP_PASSWORD_PROPERTY;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.SMTP_PORT_PROPERTY;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.SMTP_SCOPES_PROPERTY;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.SMTP_TOKEN_ENDPOINT_PROPERTY;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.SMTP_USER_PROPERTY;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.STATISTICS_KEY;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.STREAM_NAME;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.STREAM_VERSION;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.TENANT_CONFIGURED_PROPERTY;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.TEXT;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.TO;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.TOKEN_ENDPOINT;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.TRACE_KEY;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.USERNAME;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.XMLNS_KEY;
import static org.wso2.carbon.identity.notification.sender.tenant.config.NotificationSenderManagementConstants.XMLNS_VALUE;
import static org.wso2.carbon.identity.notification.sender.tenant.config.utils.NotificationSenderSecretProcessor.decryptCredential;
import static org.wso2.carbon.identity.notification.sender.tenant.config.utils.NotificationSenderSecretProcessor.encryptCredential;

/**
 * Util class for notification sender.
 */
public class NotificationSenderUtils {

    private static final Log LOG = LogFactory.getLog(NotificationSenderUtils.class);

    /**
     * Generate EmailPublisher.xml input stream.
     *
     * @param emailSender Email sender post body.
     * @return Input stream of the EmailPublisher.
     * @throws ParserConfigurationException Parser configuration exception.
     * @throws TransformerException         Transformer exception.
     */
    public static InputStream generateEmailPublisher(EmailSenderDTO emailSender)
            throws ParserConfigurationException, TransformerException, NotificationSenderManagementServerException {

        Map<String, String> properties = emailSender.getProperties();
        DocumentBuilderFactory documentFactory = IdentityUtil.getSecuredDocumentBuilderFactory();
        DocumentBuilder documentBuilder = documentFactory.newDocumentBuilder();
        Document document = documentBuilder.newDocument();
        // Root element (eventPublisher).
        Element root = document.createElement(ROOT_ELEMENT);
        document.appendChild(root);
        // Collect event publisher attributes to a map and set attributes to root element.
        addEventPublisherAttributes(emailSender, document, root);
        // Add 'From' element (event stream details) to event publisher.
        addFromElement(properties, document, root);
        // Add 'Mapping' element (output mapping details) to event publisher.
        addMappingElementToEmailEventPublisher(document, root);
        // Add 'To' element (event adapter details) to event publisher.
        addToElementToEmailEventPublisher(emailSender, properties, document, root);
        DOMSource xmlSource = new DOMSource(document);
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        Result outputTarget = new StreamResult(outputStream);
        Transformer transformer = IdentityUtil.getSecuredTransformerFactory().newTransformer();
        transformer.transform(xmlSource, outputTarget);
        return new ByteArrayInputStream(outputStream.toByteArray());
    }

    /**
     * Generate EmailPublisher.xml input stream for HTTP-Based Email Publisher.
     *
     * @param emailSender Email sender post body.
     * @return Input stream of the EmailPublisher.
     * @throws ParserConfigurationException Parser configuration exception.
     * @throws TransformerException         Transformer exception.
     */
    public static InputStream generateHTTPBasedEmailPublisher(EmailSenderDTO emailSender)
            throws ParserConfigurationException, TransformerException, NotificationSenderManagementServerException {

        Map<String, String> properties = emailSender.getProperties();
        DocumentBuilderFactory documentFactory = IdentityUtil.getSecuredDocumentBuilderFactory();
        DocumentBuilder documentBuilder = documentFactory.newDocumentBuilder();
        Document document = documentBuilder.newDocument();
        Element root = document.createElement(ROOT_ELEMENT);
        document.appendChild(root);
        addEventPublisherAttributes(emailSender, document, root);
        addFromElement(properties, document, root);
        addMappingElementToHTTPEmailEventPublisher(emailSender, document, root);
        addToElementToHTTPEmailEventPublisher(emailSender, properties, document, root);
        DOMSource xmlSource = new DOMSource(document);
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        Result outputTarget = new StreamResult(outputStream);
        Transformer transformer = IdentityUtil.getSecuredTransformerFactory().newTransformer();
        transformer.transform(xmlSource, outputTarget);
        return new ByteArrayInputStream(outputStream.toByteArray());
    }

    /**
     * Generate SMSPublisher.xml input stream.
     *
     * @param smsSender SMS sender post body.
     * @return Input stream of the SMSPublisher.
     * @throws ParserConfigurationException Parser configuration exception.
     * @throws TransformerException         Transformer exception.
     */
    public static InputStream generateSMSPublisher(SMSSenderDTO smsSender)
            throws ParserConfigurationException, TransformerException {

        Map<String, String> properties = smsSender.getProperties();
        DocumentBuilderFactory documentFactory = IdentityUtil.getSecuredDocumentBuilderFactory();
        DocumentBuilder documentBuilder = documentFactory.newDocumentBuilder();
        Document document = documentBuilder.newDocument();
        // Root element (eventPublisher).
        Element root = document.createElement(ROOT_ELEMENT);
        document.appendChild(root);
        // Collect event publisher attributes to a map and set attributes to root element.
        addEventPublisherAttributes(smsSender, document, root);
        // Add 'From' element (event stream details) to event publisher.
        addFromElement(properties, document, root);
        // Add 'Mapping' element (output mapping details) to event publisher.
        addMappingElementToSMSEventPublisher(smsSender, properties, document, root);
        // Add 'To' element (event adapter details) to event publisher.
        addToElementToSMSEventPublisher(smsSender, properties, document, root);
        DOMSource xmlSource = new DOMSource(document);
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        Result outputTarget = new StreamResult(outputStream);
        Transformer transformer = IdentityUtil.getSecuredTransformerFactory().newTransformer();
        transformer.transform(xmlSource, outputTarget);
        return new ByteArrayInputStream(outputStream.toByteArray());
    }

    /**
     * Convert AuthProperty list to a map with proper prefixes.
     *
     * @param authentication Authentication object.
     * @param mapToBeUpdated Map to be updated with authentication properties.
     * @deprecated Does not encrypt sensitive properties before persisting them. Use
     * {@link #addAuthenticationPropertiesWithEncryption(Map, Authentication)} instead.
     */
    @Deprecated
    public static void addAuthenticationProperties(Map<String, String> mapToBeUpdated, Authentication authentication) {

        if (authentication != null) {
            mapToBeUpdated.put(AUTH_TYPE_PREFIX, authentication.getType().name());
            authentication.getProperties().forEach((propKey, propValue) ->
                    mapToBeUpdated.put(AUTH_EXTERNAL_PROP_PREFIX + propKey, propValue)
            );
            authentication.getInternalProperties().forEach((propKey, propValue) ->
                    mapToBeUpdated.put(AUTH_INTERNAL_PROP_PREFIX + propKey, propValue)
            );
        }
    }

    /**
     * Convert AuthProperty list to a map with proper prefixes. Sensitive properties (client credentials,
     * resource-owner credentials, and the cached internal access token) are encrypted and stored via the
     * secret manager rather than as plain config attributes - matching how the HTTP-based Email sender
     * already persists these same kinds of properties.
     *
     * @param authentication Authentication object.
     * @param mapToBeUpdated Map to be updated with authentication properties.
     * @throws SecretManagementException If an error occurs while encrypting a sensitive property.
     */
    public static void addAuthenticationPropertiesWithEncryption(Map<String, String> mapToBeUpdated,
                                                                  Authentication authentication)
            throws SecretManagementException {

        if (authentication != null) {
            String authType = authentication.getType().name();
            mapToBeUpdated.put(AUTH_TYPE_PREFIX, authType);
            for (Map.Entry<String, String> entry : authentication.getProperties().entrySet()) {
                String propKey = entry.getKey();
                String propValue = isSensitiveSMSAuthProperty(propKey)
                        ? encryptCredential(SMS_PROVIDER, authType, propKey, entry.getValue())
                        : entry.getValue();
                mapToBeUpdated.put(AUTH_EXTERNAL_PROP_PREFIX + propKey, propValue);
            }
            for (Map.Entry<String, String> entry : authentication.getInternalProperties().entrySet()) {
                String propKey = entry.getKey();
                mapToBeUpdated.put(AUTH_INTERNAL_PROP_PREFIX + propKey,
                        encryptCredential(SMS_PROVIDER, authType, propKey, entry.getValue()));
            }
        }
    }

    /**
     * Whether the given SMS authentication property key holds a value sensitive enough to require
     * secret-manager encryption rather than plain config-attribute storage.
     *
     * <p>Note: SMS's own {@link Authentication.Property#USERNAME} and {@link Authentication.Property#VALUE}
     * are the literals "username" and "value" - distinct from the shared
     * {@code NotificationSenderManagementConstants.USERNAME} ("userName") and {@code API_KEY_VALUE}
     * ("apiKeyValue") that Email's schema uses. Comparing against Email's constants here would silently skip
     * encrypting SMS's resource-owner username and API key value.
     *
     * @param propertyKey Authentication property key (unprefixed).
     * @return true if the property should be encrypted before persisting.
     */
    private static boolean isSensitiveSMSAuthProperty(String propertyKey) {

        return CLIENT_ID.equals(propertyKey) || CLIENT_SECRET.equals(propertyKey)
                || Authentication.Property.USERNAME.getName().equals(propertyKey) || PASSWORD.equals(propertyKey)
                || ACCESS_TOKEN_PROP.equals(propertyKey) || Authentication.Property.VALUE.getName().equals(propertyKey);
    }

    /**
     * Decrypt an SMS *external* authentication property that is expected to be secret-manager encrypted (only
     * the sensitive ones - not every external property is encrypted, e.g. {@code tokenEndpoint}/{@code scopes}
     * never are). Falls back to the raw stored value if decryption fails - covering senders configured before
     * secret-manager based storage was introduced for SMS, whose values are still plain text.
     *
     * @param propertyKey Authentication property key (unprefixed).
     * @param value       Stored value (a secret reference, or a legacy plain-text value).
     * @param authType    Authentication type the property was persisted under.
     * @return The decrypted value, or the original value if it isn't (or is no longer) encrypted.
     */
    private static String decryptIfSensitiveSMSAuthProperty(String propertyKey, String value, String authType) {

        if (!isSensitiveSMSAuthProperty(propertyKey)) {
            return value;
        }
        return decryptSMSAuthPropertyOrFallback(propertyKey, value, authType);
    }

    /**
     * Decrypt an SMS *internal* authentication property (the cached access token, refresh token, etc.).
     * Unlike external properties, every internal property is unconditionally encrypted on write - so, unlike
     * {@link #decryptIfSensitiveSMSAuthProperty}, there's no per-property sensitivity check here: decryption is
     * always attempted, with the same plaintext fallback for legacy data.
     *
     * @param propertyKey Authentication internal property key (unprefixed).
     * @param value       Stored value (a secret reference, or a legacy plain-text value).
     * @param authType    Authentication type the property was persisted under.
     * @return The decrypted value, or the original value if it isn't (or is no longer) encrypted.
     */
    private static String decryptInternalSMSAuthProperty(String propertyKey, String value, String authType) {

        return decryptSMSAuthPropertyOrFallback(propertyKey, value, authType);
    }

    private static String decryptSMSAuthPropertyOrFallback(String propertyKey, String value, String authType) {

        try {
            return decryptCredential(SMS_PROVIDER, authType, propertyKey);
        } catch (SecretManagementException e) {
            LOG.warn("Unable to resolve property '" + propertyKey + "' for SMS auth type '" + authType +
                    "' from the secret manager - falling back to the stored value. This is expected for a " +
                    "sender not yet migrated to secret-manager storage; if it persists after the sender has " +
                    "been re-saved, it may indicate a secret-manager issue.", e);
            return value;
        }
    }

    private static void addEventPublisherAttributes(EmailSenderDTO emailSender, Document document, Element root) {

        Map<String, String> eventPublisherAttributes = new HashMap<>();
        eventPublisherAttributes.put(PUBLISHER_NAME, emailSender.getName());
        eventPublisherAttributes.put(STATISTICS_KEY, DISABLE);
        eventPublisherAttributes.put(TRACE_KEY, DISABLE);
        eventPublisherAttributes.put(XMLNS_KEY, XMLNS_VALUE);
        // Set attributes to root element.
        for (Map.Entry<String, String> eventPublisherAttribute : eventPublisherAttributes.entrySet()) {
            Attr publisherAttributes = document.createAttribute(eventPublisherAttribute.getKey());
            publisherAttributes.setValue(eventPublisherAttribute.getValue());
            root.setAttributeNode(publisherAttributes);
        }
    }

    private static void addEventPublisherAttributes(SMSSenderDTO smsSender, Document document, Element root) {

        Map<String, String> eventPublisherAttributes = new HashMap<>();
        eventPublisherAttributes.put(PUBLISHER_NAME, smsSender.getName());
        eventPublisherAttributes.put(PROCESSING_KEY, ENABLE);
        eventPublisherAttributes.put(STATISTICS_KEY, DISABLE);
        eventPublisherAttributes.put(TRACE_KEY, DISABLE);
        eventPublisherAttributes.put(XMLNS_KEY, XMLNS_VALUE);
        // Set attributes to root element.
        for (Map.Entry<String, String> eventPublisherAttribute : eventPublisherAttributes.entrySet()) {
            Attr publisherAttributes = document.createAttribute(eventPublisherAttribute.getKey());
            publisherAttributes.setValue(eventPublisherAttribute.getValue());
            root.setAttributeNode(publisherAttributes);
        }
    }

    private static void addFromElement(Map<String, String> properties, Document document, Element root) {

        Element from = document.createElement(FROM);
        root.appendChild(from);
        // Set attributes to From element.
        Attr streamNameAttr = document.createAttribute(STREAM_NAME);
        streamNameAttr.setValue(properties.get(STREAM_NAME));
        from.setAttributeNode(streamNameAttr);
        Attr streamVersionAttr = document.createAttribute(STREAM_VERSION);
        streamVersionAttr.setValue(properties.get(STREAM_VERSION));
        from.setAttributeNode(streamVersionAttr);
    }

    private static void addMappingElementToEmailEventPublisher(Document document, Element root) {

        Element mapping = document.createElement(MAPPING);
        root.appendChild(mapping);
        // Set attributes to mapping element.
        Attr customMappingAttr = document.createAttribute(CUSTOM_MAPPING_KEY);
        customMappingAttr.setValue(ENABLE);
        mapping.setAttributeNode(customMappingAttr);
        Attr mappingTypeAttr = document.createAttribute(MAPPING_TYPE_KEY);
        mappingTypeAttr.setValue(TEXT);
        mapping.setAttributeNode(mappingTypeAttr);
        // Inline element.
        Element inline = document.createElement(INLINE);
        inline.appendChild(document.createTextNode(EMAIL_INLINE_BODY));
        mapping.appendChild(inline);
    }

    private static void addMappingElementToHTTPEmailEventPublisher(EmailSenderDTO emailSender, Document document,
                                                                   Element root) {

        Element mapping = document.createElement(MAPPING);
        root.appendChild(mapping);
        // Set attributes to mapping element.
        Attr customMappingAttr = document.createAttribute(CUSTOM_MAPPING_KEY);
        customMappingAttr.setValue(ENABLE);
        mapping.setAttributeNode(customMappingAttr);

        Attr mappingTypeAttr = document.createAttribute(MAPPING_TYPE_KEY);
        if (emailSender.getProperties().containsKey(CONTENT_TYPE)) {
            if (StringUtils.equalsIgnoreCase(FORM, emailSender.getProperties().get(CONTENT_TYPE))) {
                mappingTypeAttr.setValue(FORM);
            } else {
                mappingTypeAttr.setValue(JSON);
            }
        } else {
            mappingTypeAttr.setValue(JSON);
        }
        mapping.setAttributeNode(mappingTypeAttr);

        // Inline element.
        Element inline = document.createElement(INLINE);
        String emailSendAPIBody;

        // If body is given as an input we expect that contains all required attributes with values.
        if (StringUtils.isNotEmpty(emailSender.getProperties().get(INLINE_BODY_PROPERTY))) {
            emailSendAPIBody = emailSender.getProperties().get(INLINE_BODY_PROPERTY);
        } else {
            emailSendAPIBody = EMAIL_INLINE_BODY;
        }
        inline.appendChild(document.createTextNode(emailSendAPIBody));
        mapping.appendChild(inline);
    }

    private static void addMappingElementToSMSEventPublisher(SMSSenderDTO smsSender, Map<String, String> properties,
                                                             Document document, Element root) {

        Element mapping = document.createElement(MAPPING);
        root.appendChild(mapping);
        // Set attributes to mapping element.
        Attr customMappingAttr = document.createAttribute(CUSTOM_MAPPING_KEY);
        customMappingAttr.setValue(ENABLE);
        mapping.setAttributeNode(customMappingAttr);
        Attr mappingTypeAttr = document.createAttribute(MAPPING_TYPE_KEY);
        mappingTypeAttr.setValue(smsSender.getContentType().toLowerCase(Locale.getDefault()));
        mapping.setAttributeNode(mappingTypeAttr);
        // Inline element.
        Element inline = document.createElement(INLINE);
        String smsSendAPIBody;
        // If body is given as an input we expect that contains all required attributes with values.
        if (StringUtils.isNotEmpty(properties.get(INLINE_BODY_PROPERTY))) {
            smsSendAPIBody = properties.get(INLINE_BODY_PROPERTY);
        } else {
            String smsSendAPIBodyTemplate = NotificationSenderTenantConfigDataHolder.getInstance()
                    .getSmsProviderPayloadTemplateManager()
                    .getSMSProviderPayloadTemplateByProvider(smsSender.getProvider()).getBody();
            smsSendAPIBody = generateSmsSendAPIBody(smsSendAPIBodyTemplate, smsSender);
        }
        inline.appendChild(document.createTextNode(smsSendAPIBody));
        mapping.appendChild(inline);
    }

    private static void addToElementToEmailEventPublisher(EmailSenderDTO emailSender, Map<String, String> properties,
                                                          Document document, Element root) throws
            NotificationSenderManagementServerException {

        Element to = document.createElement(TO);
        root.appendChild(to);
        // Set attributes to element.
        Attr eventAdapterTypeAttr = document.createAttribute(ADAPTER_TYPE_KEY);
        eventAdapterTypeAttr.setValue(ADAPTER_TYPE_EMAIL_VALUE);
        to.setAttributeNode(eventAdapterTypeAttr);
        // Take adapter properties to a map.
        Map<String, String> adapterProperties = new HashMap<>();
        adapterProperties.put(TENANT_CONFIGURED_PROPERTY, Boolean.TRUE.toString());
        adapterProperties.put(EMAIL_ADDRESS_PROPERTY, EMAIL_ADDRESS_VALUE);
        adapterProperties.put(EMAIL_TYPE_PROPERTY, EMAIL_TYPE_VALUE);
        adapterProperties.put(EMAIL_SUBJECT_PROPERTY, EMAIL_SUBJECT_VALUE);
        try {
            if (StringUtils.isNotEmpty(emailSender.getPassword())) {
                adapterProperties.put(SMTP_PASSWORD_PROPERTY, encryptCredential(EMAIL_PROVIDER, BASIC, PASSWORD,
                        emailSender.getPassword()));
            }
            if (StringUtils.isNotEmpty(emailSender.getFromAddress())) {
                adapterProperties.put(SMTP_FROM_PROPERTY, emailSender.getFromAddress());
            }
            if (StringUtils.isNotEmpty(emailSender.getUsername())) {
                adapterProperties.put(SMTP_USER_PROPERTY, encryptCredential(EMAIL_PROVIDER, BASIC, USERNAME,
                        emailSender.getUsername()));
            }
            if (StringUtils.isNotEmpty(emailSender.getSmtpServerHost())) {
                adapterProperties.put(SMTP_HOST_PROPERTY, emailSender.getSmtpServerHost());
            }
            if (StringUtils.isNotBlank(String.valueOf(emailSender.getSmtpPort()))) {
                adapterProperties.put(SMTP_PORT_PROPERTY, String.valueOf(emailSender.getSmtpPort()));
            }
            if (StringUtils.isNotEmpty(emailSender.getAuthType())) {
                adapterProperties.put(SMTP_AUTH_TYPE_PROPERTY, emailSender.getAuthType());
            }
            if (StringUtils.isNotEmpty(emailSender.getProperties().get(CLIENT_ID))) {
                adapterProperties.put(SMTP_CLIENT_ID_PROPERTY, encryptCredential(EMAIL_PROVIDER, CLIENT_CREDENTIAL,
                        CLIENT_ID, emailSender.getProperties().get(CLIENT_ID)));
            }
            if (StringUtils.isNotEmpty(emailSender.getProperties().get(CLIENT_SECRET))) {
                adapterProperties.put(SMTP_CLIENT_SECRET_PROPERTY, encryptCredential(EMAIL_PROVIDER, CLIENT_CREDENTIAL,
                        CLIENT_SECRET, emailSender.getProperties().get(CLIENT_SECRET)));
            }
            if (StringUtils.isNotEmpty(emailSender.getProperties().get(TOKEN_ENDPOINT))) {
                adapterProperties.put(SMTP_TOKEN_ENDPOINT_PROPERTY, emailSender.getProperties().get(TOKEN_ENDPOINT));
            }
            if (StringUtils.isNotEmpty(emailSender.getProperties().get(SCOPES))) {
                adapterProperties.put(SMTP_SCOPES_PROPERTY, emailSender.getProperties().get(SCOPES));
            }
            for (Map.Entry<String, String> property : properties.entrySet()) {
                if (!(PROPERTIES_TO_SKIP_AT_ADAPTER_CONFIG.contains(property.getKey()) ||
                        property.getKey().startsWith(INLINE_BODY_PARAM_PREFIX))) {
                    adapterProperties.put(property.getKey(), property.getValue());
                }
            }
            // Add properties.
            for (Map.Entry<String, String> property : adapterProperties.entrySet()) {
                Element adapterProperty = document.createElement(ADAPTER_PROPERTY);
                Attr attribute = document.createAttribute(ADAPTER_PROPERTY_NAME);
                attribute.setValue(property.getKey());
                adapterProperty.setAttributeNode(attribute);
                adapterProperty.appendChild(document.createTextNode(property.getValue()));
                to.appendChild(adapterProperty);
            }
        } catch (SecretManagementException e) {
            throw new NotificationSenderManagementServerException(ERROR_CODE_ERROR_UPDATING_PUSH_SENDER_PROPERTIES,
                    emailSender.getName(), e);
        }
    }

    private static void addToElementToHTTPEmailEventPublisher
            (EmailSenderDTO emailSender, Map<String, String> properties, Document document, Element root)
            throws NotificationSenderManagementServerException {

        Element to = document.createElement(TO);
        root.appendChild(to);
        // Set attributes to element.
        Attr eventAdapterTypeAttr = document.createAttribute(ADAPTER_TYPE_KEY);
        eventAdapterTypeAttr.setValue(ADAPTER_TYPE_HTTP_VALUE);
        to.setAttributeNode(eventAdapterTypeAttr);
        // Take adapter properties to a map.
        Map<String, String> adapterProperties = new HashMap<>();
        adapterProperties.put(TENANT_CONFIGURED_PROPERTY, Boolean.TRUE.toString());
        if (StringUtils.isNotBlank(emailSender.getProviderURL())) {
            adapterProperties.put(HTTP_URL_PROPERTY, emailSender.getProviderURL());
        } else {
            adapterProperties.put(HTTP_URL_PROPERTY, StringUtils.EMPTY);
        }
        // Default client method is httpPost. Can be changed by configuring properties.
        if (StringUtils.equalsIgnoreCase(PUT, emailSender.getProperties().get(CLIENT_HTTP_METHOD_PROPERTY))) {
            adapterProperties.put(CLIENT_HTTP_METHOD_PROPERTY, CONSTANT_HTTP_PUT);
        } else {
            adapterProperties.put(CLIENT_HTTP_METHOD_PROPERTY, CONSTANT_HTTP_POST);
        }

        try {
            boolean isPasswordGrant = PASSWORD_CREDENTIAL.equalsIgnoreCase(emailSender.getAuthType());
            if (StringUtils.isNotEmpty(emailSender.getAuthType())) {
                adapterProperties.put(HTTP_AUTH_TYPE_PROPERTY, emailSender.getAuthType());
            }
            if (StringUtils.isNotEmpty(emailSender.getProperties().get(USERNAME))) {
                adapterProperties.put(HTTP_USERNAME_PROPERTY, encryptCredential(EMAIL_PROVIDER,
                        isPasswordGrant ? PASSWORD_CREDENTIAL : BASIC, USERNAME,
                        emailSender.getProperties().get(USERNAME)));
            }
            if (StringUtils.isNotEmpty(emailSender.getProperties().get(PASSWORD))) {
                adapterProperties.put(HTTP_PASSWORD_PROPERTY, encryptCredential(EMAIL_PROVIDER,
                        isPasswordGrant ? PASSWORD_CREDENTIAL : BASIC, PASSWORD,
                        emailSender.getProperties().get(PASSWORD)));
            }
            if (StringUtils.isNotEmpty(emailSender.getProperties().get(CLIENT_ID))) {
                adapterProperties.put(HTTP_CLIENT_ID_PROPERTY, encryptCredential(EMAIL_PROVIDER,
                        isPasswordGrant ? PASSWORD_CREDENTIAL : CLIENT_CREDENTIAL, CLIENT_ID,
                        emailSender.getProperties().get(CLIENT_ID)));
            }
            if (StringUtils.isNotEmpty(emailSender.getProperties().get(CLIENT_SECRET))) {
                adapterProperties.put(HTTP_CLIENT_SECRET_PROPERTY, encryptCredential(EMAIL_PROVIDER,
                        isPasswordGrant ? PASSWORD_CREDENTIAL : CLIENT_CREDENTIAL, CLIENT_SECRET,
                        emailSender.getProperties().get(CLIENT_SECRET)));
            }
            if (StringUtils.isNotEmpty(emailSender.getProperties().get(TOKEN_ENDPOINT))) {
                adapterProperties.put(HTTP_TOKEN_ENDPOINT_PROPERTY, emailSender.getProperties().get(TOKEN_ENDPOINT));
            }
            if (StringUtils.isNotEmpty(emailSender.getProperties().get(SCOPES))) {
                adapterProperties.put(HTTP_SCOPES_PROPERTY, emailSender.getProperties().get(SCOPES));
            }
            if (StringUtils.isNotEmpty(emailSender.getProperties().get(ACCESS_TOKEN_PROP))) {
                adapterProperties.put(HTTP_ACCESS_TOKEN_PROPERTY, encryptCredential(EMAIL_PROVIDER, BEARER,
                        ACCESS_TOKEN_PROP, emailSender.getProperties().get(ACCESS_TOKEN_PROP)));
            }
            if (StringUtils.isNotEmpty(emailSender.getProperties().get(API_KEY_HEADER))) {
                adapterProperties.put(HTTP_API_KEY_HEADER_PROPERTY, emailSender.getProperties().get(API_KEY_HEADER));
            }
            if (StringUtils.isNotEmpty(emailSender.getProperties().get(API_KEY_VALUE))) {
                adapterProperties.put(HTTP_API_KEY_VALUE_PROPERTY, encryptCredential(EMAIL_PROVIDER, API_KEY,
                        API_KEY_VALUE, emailSender.getProperties().get(API_KEY_VALUE)));
            }
            for (Map.Entry<String, String> property : properties.entrySet()) {
                if (!(PROPERTIES_TO_SKIP_AT_ADAPTER_CONFIG.contains(property.getKey()) ||
                        PROPERTIES_TO_SKIP_AT_HTTP_ADAPTER_CONFIG.contains(property.getKey()) ||
                        property.getKey().startsWith(INLINE_BODY_PARAM_PREFIX))) {
                    adapterProperties.put(property.getKey(), property.getValue());
                }
            }
            // Add properties.
            for (Map.Entry<String, String> property : adapterProperties.entrySet()) {
                Element adapterProperty = document.createElement(ADAPTER_PROPERTY);
                Attr attribute = document.createAttribute(ADAPTER_PROPERTY_NAME);
                attribute.setValue(property.getKey());
                adapterProperty.setAttributeNode(attribute);
                adapterProperty.appendChild(document.createTextNode(property.getValue()));
                to.appendChild(adapterProperty);
            }
        } catch (SecretManagementException e) {
            throw new NotificationSenderManagementServerException(ERROR_CODE_ERROR_ADDING_NOTIFICATION_SENDER_SECRETS,
                    emailSender.getName(), e);
        }
    }

    private static void addToElementToSMSEventPublisher(SMSSenderDTO smsSender, Map<String, String> properties,
                                                        Document document, Element root) {

        Element to = document.createElement(TO);
        root.appendChild(to);
        // Set attributes to to element.
        Attr eventAdapterTypeAttr = document.createAttribute(ADAPTER_TYPE_KEY);
        eventAdapterTypeAttr.setValue(ADAPTER_TYPE_HTTP_VALUE);
        to.setAttributeNode(eventAdapterTypeAttr);
        // Take adapter properties to a map.
        Map<String, String> adapterProperties = new HashMap<>();
        if (StringUtils.isNotBlank(smsSender.getProviderURL())) {
            adapterProperties.put(HTTP_URL_PROPERTY, smsSender.getProviderURL());
        } else {
            adapterProperties.put(HTTP_URL_PROPERTY, StringUtils.EMPTY);
        }
        addAuthenticationProperties(adapterProperties, smsSender.getAuthentication());

        // Default client method is httpPost. Can be changed by configuring properties.
        adapterProperties.put(CLIENT_HTTP_METHOD_PROPERTY, CONSTANT_HTTP_POST);
        for (Map.Entry<String, String> property : properties.entrySet()) {
            if (!(PROPERTIES_TO_SKIP_AT_ADAPTER_CONFIG.contains(property.getKey()) ||
                    property.getKey().startsWith(INLINE_BODY_PARAM_PREFIX))) {
                adapterProperties.put(property.getKey(), property.getValue());
            }
        }
        // Add properties.
        for (Map.Entry<String, String> property : adapterProperties.entrySet()) {
            Element adapterProperty = document.createElement(ADAPTER_PROPERTY);
            Attr attribute = document.createAttribute(ADAPTER_PROPERTY_NAME);
            attribute.setValue(property.getKey());
            adapterProperty.setAttributeNode(attribute);
            adapterProperty.appendChild(document.createTextNode(property.getValue()));
            to.appendChild(adapterProperty);
        }
    }

    /**
     * Generate SMS send API body using template and input params.
     *
     * @param smsSendAPIBodyTemplate    SMS sender's send SMS API payload template.
     * @param smsSender                 SMS sender post body.
     * @return Inline body for SMSPublisher.
     */
    private static String generateSmsSendAPIBody(String smsSendAPIBodyTemplate, SMSSenderDTO smsSender) {

        String inlineBody = smsSendAPIBodyTemplate;
        Map<String, String> inlineBodyProperties = new HashMap<>();
        /*
        key, secret, sender inputs or any property defined with key value starting from "body." are considered
        when generating the inline body of SMS publisher.
         */
        if (StringUtils.isNotEmpty(smsSender.getKey())) {
            inlineBodyProperties.put(KEY, smsSender.getKey());
        }
        if (StringUtils.isNotEmpty(smsSender.getSecret())) {
            inlineBodyProperties.put(SECRET, smsSender.getSecret());
        }
        if (StringUtils.isNotEmpty(smsSender.getSender())) {
            inlineBodyProperties.put(SENDER, smsSender.getSender());
        }
        inlineBodyProperties.putAll(smsSender.getProperties());

        for (Map.Entry property : inlineBodyProperties.entrySet()) {
            inlineBody =
                    inlineBody.replace(PLACEHOLDER_IDENTIFIER + property.getKey(), (CharSequence) property.getValue());
        }
        return inlineBody;
    }

    /**
     * Build an SMS sender response from SMS sender's resource object.
     *
     * @param resource SMS sender resource object.
     * @return SMS sender response.
     */
    public static SMSSenderDTO buildSmsSenderFromResource(Resource resource) {

        SMSSenderDTO.Builder smsSenderBuilder = new SMSSenderDTO.Builder();
        smsSenderBuilder.name(resource.getResourceName());

        // Skip STREAM_NAME, STREAM_VERSION and PUBLISHER_TYPE_PROPERTY properties which are stored for internal use.
        Map<String, String> attributesMap =
                resource.getAttributes().stream()
                        .filter(attribute -> !(INTERNAL_PROPERTIES.contains(attribute.getKey())))
                        .filter(attribute -> attribute.getValue() != null)
                        .collect(Collectors.toMap(Attribute::getKey, Attribute::getValue));
        // Read ahead since iteration order over attributesMap is not guaranteed, and decrypting the
        // external/internal auth properties below needs to know the auth type to look up the secret
        // under the matching tag.
        String authType = attributesMap.get(AUTH_TYPE_PREFIX);
        Map<String, String> internalAuthProp = new HashMap<>();
        for (Map.Entry<String, String> attributeEntry : attributesMap.entrySet()) {
            String key = attributeEntry.getKey();
            String value = attributeEntry.getValue();
            switch (key) {
                case PROVIDER:
                    smsSenderBuilder.provider(value);
                    break;
                case PROVIDER_URL:
                    smsSenderBuilder.providerURL(value);
                    break;
                case KEY:
                    smsSenderBuilder.key(value);
                    break;
                case SECRET:
                    smsSenderBuilder.secret(value);
                    break;
                case SENDER:
                    smsSenderBuilder.sender(value);
                    break;
                case CONTENT_TYPE:
                    smsSenderBuilder.contentType(value);
                    break;
                case AUTH_TYPE_PREFIX:
                    smsSenderBuilder.authType(value);
                    break;
                default:
                    if (StringUtils.startsWith(key, AUTH_EXTERNAL_PROP_PREFIX)) {
                        String propKey = StringUtils.removeStart(key, AUTH_EXTERNAL_PROP_PREFIX);
                        smsSenderBuilder.addAuthProperty(propKey,
                                decryptIfSensitiveSMSAuthProperty(propKey, value, authType));
                    } else if (StringUtils.startsWith(key, AUTH_INTERNAL_PROP_PREFIX)) {
                        String propKey = StringUtils.removeStart(key, AUTH_INTERNAL_PROP_PREFIX);
                        internalAuthProp.put(propKey, decryptInternalSMSAuthProperty(propKey, value, authType));
                    } else {
                        smsSenderBuilder.addProperty(key, value);
                    }
                    break;
            }
        }

        try {
            SMSSenderDTO smsSenderDTO = smsSenderBuilder.build();
            internalAuthProp.keySet().forEach(internalAuthProperty ->
                smsSenderDTO.getAuthentication().addInternalProperty(
                        internalAuthProperty, internalAuthProp.get(internalAuthProperty))
                );
            return smsSenderDTO;
        } catch (NotificationSenderManagementException e) {
            // This exception won't occur as we are not setting any invalid values.
            return null;
        }
    }

    /**
     * Build Resource by Push sender DTO.
     *
     * @param pushSender PushSender DTO.
     * @param pushProvider  PushProvider pushProvider.
     * @return Resource object.
     */
    public static Resource buildResourceFromPushSender(PushSenderDTO pushSender, PushProvider pushProvider)
            throws NotificationSenderManagementServerException {

        try {
            pushSender.setProperties(pushProvider.preProcessProperties(buildPushSenderData(pushSender)));
            pushSender.setProperties(pushProvider.storePushProviderSecretProperties(buildPushSenderData(pushSender)));
        } catch (PushProviderException e) {
            throw new NotificationSenderManagementServerException(ERROR_CODE_ERROR_PROCESSING_PUSH_SENDER_PROPERTIES,
                    pushSender.getName(), e);
        }

        Resource resource = new Resource();
        resource.setResourceName(pushSender.getName());
        Map<String, String> pushSenderAttributes = pushSender.getProperties();
        pushSenderAttributes.put(PROVIDER, pushSender.getProvider());
        List<Attribute> resourceAttributes =
                pushSenderAttributes.entrySet().stream()
                        .filter(attribute -> attribute.getValue() != null && !"null".equals(attribute.getValue()))
                        .map(attribute -> new Attribute(attribute.getKey(), attribute.getValue()))
                        .collect(Collectors.toList());
        resource.setAttributes(resourceAttributes);
        return resource;
    }

    /**
     * Build a push sender response from push sender's resource object.
     *
     * @param resource Push sender resource object.
     * @param isProcessProperties Is conditionally process the values of the push sender properties.
     * @return Push sender response.
     */
    public static PushSenderDTO buildPushSenderFromResource(Resource resource, boolean isProcessProperties)
            throws NotificationSenderManagementServerException {

        PushSenderDTO pushSender = new PushSenderDTO();
        pushSender.setName(resource.getResourceName());
        pushSender.setProviderId(resource.getResourceId());
        Map<String, String> attributesMap =
                resource.getAttributes().stream()
                        .filter(attribute -> !(INTERNAL_PROPERTIES.contains(attribute.getKey())))
                        .collect(Collectors.toMap(Attribute::getKey, Attribute::getValue));
        attributesMap.forEach((key, value) -> {
            if (key.equals(PROVIDER)) {
                pushSender.setProvider(value);
            } else {
                pushSender.getProperties().put(key, value);
            }
        });

        if (!isProcessProperties) {
            return pushSender;
        }

        try {
            /*
            * When the subOrganization tries to inherit push sender configurations from the parent organization,
            * to retrieve the secret properties of the push sender from parent organization, we need to start the
            * tenant flow with the tenant domain of the parent organization since, the secrets of the push sender
            * are stored against the parent organization.
            * */
            FrameworkUtils.startTenantFlow(resource.getTenantDomain());
            PushProvider provider = getPushProvider(pushSender);
            pushSender.setProperties(provider.retrievePushProviderSecretProperties(buildPushSenderData(pushSender)));
            pushSender.setProperties(provider.postProcessProperties(buildPushSenderData(pushSender)));
        } catch (PushProviderException e) {
            throw new NotificationSenderManagementServerException(ERROR_CODE_ERROR_PROCESSING_PUSH_SENDER_PROPERTIES,
                    pushSender.getName(), e);
        } finally {
            FrameworkUtils.endTenantFlow();
        }
        return pushSender;
    }

    /**
     * This method is used to trigger any push provider specific operations when updating push sender properties.
     *
     * @param pushSender Push sender DTO.
     */
    public static void updatePushSenderCredentials(PushSenderDTO pushSender, PushProvider pushProvider,
                                                   String tenantDomain)
            throws NotificationSenderManagementServerException {

        try {
            pushProvider.updateCredentials(buildPushSenderData(pushSender), tenantDomain);
        } catch (PushProviderException e) {
            throw new NotificationSenderManagementServerException(ERROR_CODE_ERROR_UPDATING_PUSH_SENDER_PROPERTIES,
                    pushSender.getName(), e);
        }
    }

    /**
     * Get the push provider for the given push sender.
     *
     * @param pushSender Push sender DTO.
     * @return Push provider.
     */
    public static PushProvider getPushProvider(PushSenderDTO pushSender)
            throws NotificationSenderManagementServerException {

        PushProvider provider = NotificationSenderTenantConfigDataHolder.getInstance()
                .getPushProvider(pushSender.getProvider());
        if (provider == null) {
            throw new NotificationSenderManagementServerException(ERROR_CODE_MATCHING_PUSH_PROVIDER_NOT_FOUND,
                    pushSender.getName());
        }
        return provider;
    }

    /**
     * Delete push sender secret properties.
     *
     * @param resource Push sender resource object.
     */
    public static void deletePushSenderSecretProperties(Resource resource)
            throws NotificationSenderManagementServerException {

        try {
            PushSenderDTO pushSender = buildPushSenderFromResource(resource, false);
            PushProvider pushProvider = getPushProvider(pushSender);
            pushProvider.deletePushProviderSecretProperties(buildPushSenderData(pushSender));
        } catch (PushProviderException e) {
            throw new NotificationSenderManagementServerException(ERROR_CODE_ERROR_DELETING_NOTIFICATION_SENDER_SECRETS,
                    e.getMessage(), e);
        }
    }

    /**
     * Get the primary tenant id of the given tenant domain.
     *
     * @return Primary tenant id.
     * @throws OrganizationManagementException If an error occurred while getting the primary tenant id.
     */
    public static int getPrimaryTenantId(String tenantDomain) throws OrganizationManagementException {

        OrganizationManager organizationManager = NotificationSenderTenantConfigDataHolder.getInstance()
                .getOrganizationManager();
        String orgId = organizationManager.resolveOrganizationId(tenantDomain);
        String primaryOrgId = organizationManager.getPrimaryOrganizationId(orgId);
        String primaryTenantDomain = organizationManager.resolveTenantDomain(primaryOrgId);
        return IdentityTenantUtil.getTenantId(primaryTenantDomain);
    }

    /**
     * Build PushSenderData from PushSenderDTO.
     *
     * @param pushSenderDTO PushSender DTO.
     * @return PushSenderData.
     */
    public static PushSenderData buildPushSenderData(PushSenderDTO pushSenderDTO) {

        PushSenderData pushSenderData = new PushSenderData();
        pushSenderData.setName(pushSenderDTO.getName());
        pushSenderData.setProvider(pushSenderDTO.getProvider());
        pushSenderData.setProperties(pushSenderDTO.getProperties());
        pushSenderData.setProviderId(pushSenderDTO.getProviderId());
        return pushSenderData;
    }

    /**
     * Build PushSender Configs Resource
     *
     * @param pushSenderConfigs Map of default push sender configurations to be set as attributes of the resource.
     * @return Default PushSender Resource
     */
    public static Resource buildNotificationSenderConfigsResource(
            String configResourceName, Map<String, String> pushSenderConfigs) {

        Resource resource = new Resource();
        resource.setResourceName(configResourceName);
        List<Attribute> resourceAttributes =
                pushSenderConfigs.entrySet().stream()
                        .filter(attribute -> attribute.getValue() != null && !"null".equals(attribute.getValue()))
                        .map(attribute -> new Attribute(attribute.getKey(), attribute.getValue()))
                        .collect(Collectors.toList());
        resource.setAttributes(resourceAttributes);
        return resource;
    }

    public static String getNotificationSenderConfigResourceName(String senderType) {

        switch (senderType) {
            case PUSH_PUBLISHER_TYPE:
                return PUSH_NOTIFICATION_CONFIGS;
            case SMS_PUBLISHER_TYPE:
                return SMS_NOTIFICATION_CONFIGS;
            case EMAIL_PUBLISHER_TYPE:
                return EMAIL_NOTIFICATION_CONFIGS;
            default:
                return null;
        }
    }
}

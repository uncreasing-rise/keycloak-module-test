package org.example.huesfederation.mappers;

import org.example.huesfederation.storage.model.HuesUserAdapter;
import org.example.huesfederation.vneid.VNeIDIdentityProvider;
import org.keycloak.models.ClientSessionContext;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.ProtocolMapperModel;
import org.keycloak.models.UserSessionModel;
import org.keycloak.protocol.oidc.mappers.*;
import org.keycloak.provider.ProviderConfigProperty;
import org.keycloak.representations.IDToken;

import java.util.ArrayList;
import java.util.List;

/**
 * Protocol mapper to include Hues-specific user attributes in OIDC tokens.
 * Supports mapping attributes like citizen_id, phone, and gender.
 */
public class HuesUserAttributeMapper extends AbstractOIDCProtocolMapper implements 
        OIDCAccessTokenMapper, 
        OIDCIDTokenMapper, 
        UserInfoTokenMapper {

    public static final String PROVIDER_ID = "hues-user-attribute-mapper";

    private static final List<ProviderConfigProperty> configProperties = new ArrayList<>();

    static {
        ProviderConfigProperty property;
        
        property = new ProviderConfigProperty();
        property.setName("user.attribute");
        property.setLabel("Hues User Attribute");
        property.setHelpText("Name of the Hues user attribute to map. Examples: " + 
                VNeIDIdentityProvider.VNEID_CCCD + ", " + 
                HuesUserAdapter.ATTR_PHONE + ", " + 
                HuesUserAdapter.ATTR_GENDER);
        property.setType(ProviderConfigProperty.LIST_TYPE);
        property.setDefaultValue(VNeIDIdentityProvider.VNEID_CCCD);
        List<String> options = new ArrayList<>();
        options.add(VNeIDIdentityProvider.VNEID_CCCD);
        options.add(HuesUserAdapter.ATTR_PHONE);
        options.add(HuesUserAdapter.ATTR_GENDER);
        options.add(HuesUserAdapter.ATTR_BIRTHDATE);
        options.add(HuesUserAdapter.ATTR_RELIGION_ID);
        property.setOptions(options);
        configProperties.add(property);

        OIDCAttributeMapperHelper.addTokenClaimNameConfig(configProperties);
        OIDCAttributeMapperHelper.addIncludeInIDTokenConfig(configProperties);
        OIDCAttributeMapperHelper.addIncludeInAccessTokenConfig(configProperties);
        OIDCAttributeMapperHelper.addIncludeInUserInfoConfig(configProperties);
    }

    @Override
    public String getDisplayCategory() {
        return "Token Mapper";
    }

    @Override
    public String getDisplayType() {
        return "Hues User Attribute";
    }

    @Override
    public String getHelpText() {
        return "Map Hues-specific user attributes to a token claim.";
    }

    @Override
    public List<ProviderConfigProperty> getConfigProperties() {
        return configProperties;
    }

    @Override
    public String getId() {
        return PROVIDER_ID;
    }

    @Override
    protected void setClaim(IDToken token, ProtocolMapperModel mappingModel, UserSessionModel userSession,
                            KeycloakSession keycloakSession, ClientSessionContext clientSessionCtx) {
        
        String attributeName = mappingModel.getConfig().get("user.attribute");
        if (attributeName == null) return;

        String attributeValue = userSession.getUser().getFirstAttribute(attributeName);
        if (attributeValue == null) return;

        Object claimValue = attributeValue;
        
        // Transform gender to human-readable if needed or keep as ID
        if (HuesUserAdapter.ATTR_GENDER.equals(attributeName)) {
            if ("1".equals(attributeValue)) claimValue = "male";
            else if ("2".equals(attributeValue)) claimValue = "female";
        }

        OIDCAttributeMapperHelper.mapClaim(token, mappingModel, claimValue);
    }
}

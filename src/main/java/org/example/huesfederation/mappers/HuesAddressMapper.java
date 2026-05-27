package org.example.huesfederation.mappers;

import org.example.huesfederation.storage.model.HuesUserAdapter;
import org.keycloak.models.ClientSessionContext;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.ProtocolMapperModel;
import org.keycloak.models.UserSessionModel;
import org.keycloak.protocol.oidc.mappers.*;
import org.keycloak.provider.ProviderConfigProperty;
import org.keycloak.representations.IDToken;
import org.keycloak.representations.AddressClaimSet;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

/**
 * Protocol mapper to include Hues-specific addresses in OIDC tokens.
 */
public class HuesAddressMapper extends AbstractOIDCProtocolMapper implements 
        OIDCAccessTokenMapper, 
        OIDCIDTokenMapper, 
        UserInfoTokenMapper {

    public static final String PROVIDER_ID = "hues-address-mapper";

    private static final List<ProviderConfigProperty> configProperties = new ArrayList<>();

    static {
        ProviderConfigProperty property;
        
        property = new ProviderConfigProperty();
        property.setName("address.type");
        property.setLabel("Address Type");
        property.setHelpText("Select which address to map.");
        property.setType(ProviderConfigProperty.LIST_TYPE);
        property.setDefaultValue(HuesUserAdapter.ATTR_HOME_ADDRESS);
        List<String> options = new ArrayList<>();
        options.add(HuesUserAdapter.ATTR_HOME_ADDRESS);
        options.add(HuesUserAdapter.ATTR_TEMPORARY_ADDRESS);
        options.add(HuesUserAdapter.ATTR_HOMETOWN_ADDRESS);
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
        return "Hues Address Mapper";
    }

    @Override
    public String getHelpText() {
        return "Map Hues structured address to a token claim.";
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
        
        String addressType = mappingModel.getConfig().get("address.type");
        if (addressType == null) return;

        String fullAddress = userSession.getUser().getFirstAttribute(addressType);
        if (fullAddress == null) return;

        // Create standard OIDC Address claim set
        AddressClaimSet address = new AddressClaimSet();
        address.setFormatted(fullAddress);
        
        // Extract prefix to get detailed fields if needed
        String prefix = switch (addressType) {
            case HuesUserAdapter.ATTR_HOME_ADDRESS -> "home_";
            case HuesUserAdapter.ATTR_TEMPORARY_ADDRESS -> "temp_";
            case HuesUserAdapter.ATTR_HOMETOWN_ADDRESS -> "hometown_";
            default -> "";
        };

        if (!prefix.isEmpty()) {
            String provinceId = userSession.getUser().getFirstAttribute(prefix + "province_id");
            String wardId = userSession.getUser().getFirstAttribute(prefix + "ward_id");
            String line = userSession.getUser().getFirstAttribute(prefix + "address_line");
            
            if (line != null) address.setStreetAddress(line);
            if (provinceId != null) address.setRegion(provinceId);
            if (wardId != null) address.setLocality(wardId);
        }

        String claimName = mappingModel.getConfig().get(OIDCAttributeMapperHelper.TOKEN_CLAIM_NAME);
        if (claimName != null && !claimName.isBlank()) {
            token.getOtherClaims().put(claimName, address);
        } else {
            token.setAddress(address);
        }
    }
}

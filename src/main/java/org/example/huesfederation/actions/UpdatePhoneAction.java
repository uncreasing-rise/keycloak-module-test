package org.example.huesfederation.actions;

import jakarta.ws.rs.core.MultivaluedMap;
import jakarta.ws.rs.core.Response;
import org.example.huesfederation.otp.MockSmsService;
import org.example.huesfederation.otp.OtpUtils;
import org.example.huesfederation.otp.SmsService;
import org.example.huesfederation.storage.model.HuesUserAdapter;
import org.jboss.logging.Logger;
import org.keycloak.authentication.RequiredActionContext;
import org.keycloak.authentication.RequiredActionProvider;
import org.keycloak.forms.login.LoginFormsProvider;
import org.keycloak.models.UserModel;
import org.keycloak.models.utils.FormMessage;

import java.util.Random;

/**
 * Required Action to force users to update and verify their phone number.
 */
public class UpdatePhoneAction implements RequiredActionProvider {

    private static final Logger logger = Logger.getLogger(UpdatePhoneAction.class);
    public static final String PROVIDER_ID = "hues-update-phone-action";
    
    private static final String AUTH_NOTE_OTP = "UPDATE_PHONE_OTP";
    private static final String AUTH_NOTE_PENDING_PHONE = "UPDATE_PHONE_PENDING";
    
    private final SmsService smsService = new MockSmsService();
    private final Random random = new Random();

    @Override
    public void evaluateTriggers(RequiredActionContext context) {
        UserModel user = context.getUser();
        String phone = user.getFirstAttribute(HuesUserAdapter.ATTR_PHONE);
        String verified = user.getFirstAttribute(HuesUserAdapter.ATTR_PHONE_VERIFIED);

        if (OtpUtils.isBlank(phone) || !"true".equals(verified)) {
            logger.debugf("User %s needs phone update/verification", user.getUsername());
            context.getUser().addRequiredAction(PROVIDER_ID);
        }
    }

    @Override
    public void requiredActionChallenge(RequiredActionContext context) {
        Response challenge = context.form()
                .createForm("update-phone.ftl");
        context.challenge(challenge);
    }

    @Override
    public void processAction(RequiredActionContext context) {
        MultivaluedMap<String, String> formData = context.getHttpRequest().getDecodedFormParameters();
        
        if (formData.containsKey("resend")) {
            handleResend(context, formData);
            return;
        }

        if (formData.containsKey("code")) {
            handleVerify(context, formData);
        } else {
            handleInitialSubmit(context, formData);
        }
    }

    private void handleInitialSubmit(RequiredActionContext context, MultivaluedMap<String, String> formData) {
        String phone = formData.getFirst("phone");
        
        if (OtpUtils.isBlank(phone) || !phone.matches("\\d{10,11}")) {
            Response challenge = context.form()
                    .addError(new FormMessage("phone", "invalidPhoneMessage"))
                    .createForm("update-phone.ftl");
            context.challenge(challenge);
            return;
        }

        sendOtp(context, phone);

        Response challenge = context.form()
                .setAttribute("phone", phone)
                .createForm("verify-phone.ftl");
        context.challenge(challenge);
    }

    private void handleVerify(RequiredActionContext context, MultivaluedMap<String, String> formData) {
        String code = formData.getFirst("code");
        String expectedHash = context.getAuthenticationSession().getAuthNote(AUTH_NOTE_OTP);
        String pendingPhone = context.getAuthenticationSession().getAuthNote(AUTH_NOTE_PENDING_PHONE);

        if (expectedHash == null || code == null || !OtpUtils.constantTimeEquals(expectedHash, OtpUtils.hashOtp(code))) {
            Response challenge = context.form()
                    .setAttribute("phone", pendingPhone)
                    .addError(new FormMessage("code", "invalidOtpMessage"))
                    .createForm("verify-phone.ftl");
            context.challenge(challenge);
            return;
        }

        // Success
        UserModel user = context.getUser();
        user.setSingleAttribute(HuesUserAdapter.ATTR_PHONE, pendingPhone);
        user.setSingleAttribute(HuesUserAdapter.ATTR_PHONE_VERIFIED, "true");
        
        context.getAuthenticationSession().removeAuthNote(AUTH_NOTE_OTP);
        context.getAuthenticationSession().removeAuthNote(AUTH_NOTE_PENDING_PHONE);
        
        context.success();
    }

    private void handleResend(RequiredActionContext context, MultivaluedMap<String, String> formData) {
        String phone = context.getAuthenticationSession().getAuthNote(AUTH_NOTE_PENDING_PHONE);
        if (phone != null) {
            sendOtp(context, phone);
        }
        
        Response challenge = context.form()
                .setAttribute("phone", phone)
                .addSuccess(new FormMessage(null, "otpSentMessage"))
                .createForm("verify-phone.ftl");
        context.challenge(challenge);
    }

    private void sendOtp(RequiredActionContext context, String phone) {
        String otp = String.format("%06d", random.nextInt(1000000));
        context.getAuthenticationSession().setAuthNote(AUTH_NOTE_OTP, OtpUtils.hashOtp(otp));
        context.getAuthenticationSession().setAuthNote(AUTH_NOTE_PENDING_PHONE, phone);
        
        smsService.sendOtp(phone, otp);
        logger.infof("OTP sent to %s for user %s", phone, context.getUser().getUsername());
    }

    @Override
    public void close() {
    }
}

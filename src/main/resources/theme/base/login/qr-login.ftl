<#import "template.ftl" as layout>
<@layout.registrationLayout displayInfo=true; section>
    <#if section = "header">
        ${msg("qrLoginTitle")}
    <#elseif section = "form">
        <div id="kc-qr-login-wrapper">
            <div id="qr-code-container" style="display: flex; justify-content: center; margin: 20px 0;"></div>

            <p style="text-align: center;">
                Open your Hue-S mobile app and scan this QR code to log in instantly.
            </p>

            <form id="kc-qr-login-form" action="${url.loginAction}" method="post" style="display:none;">
                <input type="hidden" name="qr_check" value="1"/>
            </form>
        </div>

        <script nonce="${cspNonce}" src="https://cdnjs.cloudflare.com/ajax/libs/qrcodejs/1.0.0/qrcode.min.js"></script>
        <script nonce="${cspNonce}">
            // The data to be encoded in the QR code
            const qrData = JSON.stringify({
                rootSessionId: "${rootSessionId}",
                tabId: "${tabId}",
                clientId: "${clientId}",
                secret: "${qrSecret}"
            });

            // Generate the QR Code
            new QRCode(document.getElementById("qr-code-container"), {
                text: qrData,
                width: 256,
                height: 256,
                colorDark : "#000000",
                colorLight : "#ffffff",
                correctLevel : QRCode.CorrectLevel.H
            });

            // Polling: Use AJAX to check status without reloading the page
            setInterval(function() {
                fetch("${url.loginAction}", {
                    method: 'POST',
                    headers: {
                        'Content-Type': 'application/x-www-form-urlencoded'
                    },
                    body: 'qr_check=1',
                    redirect: 'follow'
                })
                .then(response => {
                    // If Keycloak tries to redirect us (which means login success), let's follow it manually
                    if (response.redirected) {
                        window.location.href = response.url;
                    }
                    // Note: If response is 200 OK, it's just Keycloak returning the same form HTML because the user hasn't scanned yet. We ignore it.
                })
                .catch(error => console.error('Error polling QR status:', error));
            }, 3000);
        </script>
    <#elseif section = "info" >
        <p>Don't have the app? Download Hue-S on App Store or Google Play.</p>
    </#if>
</@layout.registrationLayout>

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
            const qrData = JSON.stringify({
                rootSessionId: "${rootSessionId}",
                tabId: "${tabId}",
                clientId: "${clientId}",
                secret: "${qrSecret}"
            });

            new QRCode(document.getElementById("qr-code-container"), {
                text: qrData,
                width: 256,
                height: 256,
                colorDark : "#000000",
                colorLight : "#ffffff",
                correctLevel : QRCode.CorrectLevel.H
            });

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
                    if (response.redirected) {
                        window.location.href = response.url;
                    }
                })
                .catch(error => console.error('Error polling QR status:', error));
            }, 3000);
        </script>
    <#elseif section = "info" >
        <p>Don't have the app? Download Hue-S on App Store or Google Play.</p>
    </#if>
</@layout.registrationLayout>

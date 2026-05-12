<#import "template.ftl" as layout>
<@layout.registrationLayout displayInfo=false displayMessage=false; section>
    <#if section = "header">
    <#elseif section = "form">
        <style>
            :root {
                color-scheme: light;
                --c-text: #1a2236;
                --c-muted: #6b7a99;
                --c-accent: #1a73e8;
                --c-accent-dark: #1558b0;
                --c-border: #dde3f0;
                --c-bg: #f0f4ff;
                --c-card: #ffffff;
                --c-error: #c0392b;
                --c-error-bg: #fff2f0;
            }

            html, body {
                overflow: hidden;
            }

            body {
                margin: 0;
                min-height: 100dvh;
                font-family: "Segoe UI", "Noto Sans", Arial, sans-serif;
                color: var(--c-text);
                background: #2d3a4a;
            }

            /* ── Reset PatternFly wrappers ── */
            .pf-v5-c-login,
            .pf-v5-c-login__container,
            .pf-v5-c-login__main,
            .pf-v5-c-login__main-body,
            .pf-v5-c-login__main-header,
            .pf-v5-c-login__main-footer {
                all: unset !important;
                display: block !important;
            }

            /* ── Page shell ── */
            .hs-shell {
                min-height: 100dvh;
                display: flex;
                flex-direction: column;
                align-items: center;
                justify-content: flex-start;
                padding: 2px 16px 8px;
                box-sizing: border-box;
            }

            /* ── Site title ── */
            .hs-site-title {
                font-size: 26px;
                font-weight: 800;
                letter-spacing: 0.04em;
                color: #4db8ff;
                margin: 0 0 8px;
                text-align: center;
            }

            /* ── Card ── */
            .hs-card {
                width: min(780px, 100%);
                background: var(--c-card);
                border-radius: 12px;
                box-shadow: 0 8px 32px rgba(0, 0, 0, 0.28);
                overflow: hidden;
                position: relative;
            }

            /* ── Back link ── */
            .hs-back {
                display: inline-flex;
                align-items: center;
                gap: 6px;
                padding: 14px 20px;
                font-size: 14px;
                color: var(--c-muted);
                text-decoration: none;
                border-bottom: 1px solid var(--c-border);
                width: 100%;
                box-sizing: border-box;
            }

            .hs-back:hover {
                color: var(--c-accent);
            }

            /* ── Card body: form | divider | qr ── */
            .hs-body {
                display: grid;
                grid-template-columns: 1fr 1px 1fr;
                min-height: 360px;
            }

            /* ── Divider ── */
            .hs-divider {
                background: var(--c-border);
                width: 1px;
            }

            /* ── Form side ── */
            .hs-form-side {
                padding: 28px 32px 32px;
                display: flex;
                flex-direction: column;
            }

            .hs-form-title {
                margin: 0 0 8px;
                font-size: 20px;
                font-weight: 700;
                text-align: center;
                color: var(--c-text);
            }

            /* Error alert */
            .hs-alert {
                background: var(--c-error-bg);
                border: 1px solid rgba(192, 57, 43, 0.3);
                color: var(--c-error);
                border-radius: 8px;
                padding: 10px 14px;
                font-size: 13px;
                margin-bottom: 16px;
                line-height: 1.45;
            }

            /* Fields */
            .hs-field {
                margin-bottom: 14px;
            }

            .hs-field label {
                display: block;
                font-size: 13px;
                font-weight: 600;
                color: var(--c-text);
                margin-bottom: 6px;
            }

            .hs-field input[type="text"],
            .hs-field input[type="password"] {
                width: 100%;
                height: 44px;
                border: 1px solid var(--c-border);
                border-radius: 8px;
                padding: 0 14px;
                font-size: 14px;
                color: var(--c-text);
                background: #fff;
                box-sizing: border-box;
                outline: none;
                transition: border-color .15s, box-shadow .15s;
            }

            .hs-field input:focus {
                border-color: var(--c-accent);
                box-shadow: 0 0 0 3px rgba(26, 115, 232, 0.15);
            }

            .hs-field-pw {
                position: relative;
            }

            .hs-field-pw input {
                padding-right: 44px;
            }

            .hs-pw-toggle {
                position: absolute;
                right: 12px;
                top: 50%;
                transform: translateY(-50%);
                background: none;
                border: none;
                cursor: pointer;
                color: var(--c-muted);
                padding: 0;
                font-size: 18px;
                line-height: 1;
            }

            /* Remember me */
            .hs-remember {
                display: flex;
                align-items: center;
                gap: 8px;
                font-size: 13px;
                color: var(--c-text);
                margin-bottom: 18px;
                cursor: pointer;
            }

            .hs-remember input[type="checkbox"] {
                width: 16px;
                height: 16px;
                accent-color: var(--c-accent);
                cursor: pointer;
            }

            /* Submit */
            .hs-submit {
                width: 100%;
                height: 44px;
                border: none;
                border-radius: 8px;
                background: var(--c-accent);
                color: #fff;
                font-size: 14px;
                font-weight: 700;
                letter-spacing: 0.04em;
                cursor: pointer;
                transition: background .15s;
            }

            .hs-submit:hover {
                background: var(--c-accent-dark);
            }

            /* Forgot password */
            .hs-forgot {
                text-align: center;
                margin-top: 14px;
                font-size: 13px;
            }

            .hs-forgot a {
                color: var(--c-muted);
                text-decoration: none;
            }

            .hs-forgot a:hover {
                color: var(--c-accent);
                text-decoration: underline;
            }

            /* ── QR side ── */
            .hs-qr-side {
                padding: 28px 32px 32px;
                display: flex;
                flex-direction: column;
                align-items: center;
                justify-content: flex-start;
                text-align: center;
                background: #fafbff;
            }

            #qr-code-container {
                width: 180px;
                height: 180px;
                border: 1px solid var(--c-border);
                border-radius: 12px;
                background: #fff;
                display: flex;
                align-items: center;
                justify-content: flex-start;
                overflow: hidden;
                position: relative;
                margin-bottom: 16px;
            }

            #qr-code-container img,
            #qr-code-container canvas {
                width: 160px !important;
                height: 160px !important;
                display: block !important;
                margin: auto !important;
                position: absolute;
                top: 50%;
                left: 50%;
                transform: translate(-50%, -50%);
            }

            .hs-qr-label {
                font-size: 15px;
                font-weight: 700;
                color: var(--c-text);
                margin: 0 0 6px;
            }

            .hs-qr-sub {
                font-size: 13px;
                color: var(--c-muted);
                margin: 0;
                line-height: 1.5;
            }

            #qr-status {
                margin-top: 10px;
                font-size: 12px;
                color: var(--c-muted);
                min-height: 16px;
            }

            .hs-qr-refresh {
                margin-top: 10px;
                height: 34px;
                border: 1px solid var(--c-border);
                background: #fff;
                color: var(--c-text);
                border-radius: 8px;
                font-size: 13px;
                font-weight: 600;
                padding: 0 12px;
                cursor: pointer;
            }
            /* ── Footer ── */
            .hs-footer {
                text-align: center;
                margin-top: 12px;
                font-size: 14px;
                color: #aab8cc;
                line-height: 1.8;
            }

            .hs-footer a {
                color: #4db8ff;
                text-decoration: none;
            }

            .hs-footer a:hover {
                text-decoration: underline;
            }

            /* ── Mobile ── */
            @media (max-width: 560px) {
                .hs-body {
                    grid-template-columns: 1fr;
                }

                .hs-divider {
                    display: none;
                }

                .hs-qr-side {
                    border-top: 1px solid var(--c-border);
                }
            }
        </style>

        <div class="hs-shell">
            <p class="hs-site-title">HUE-S SSO</p>

            <div class="hs-card">
                <a class="hs-back" href="#">&#8249; Quay lại</a>

                <#if message?has_content>
                    <div style="padding: 0 32px; margin-top: 16px;">
                        <div class="hs-alert" role="alert">${message.summary}</div>
                    </div>
                </#if>

                <div class="hs-body">
                    <!-- Form side -->
                    <section class="hs-form-side">
                        <h2 class="hs-form-title">Đăng nhập</h2>

                        <form id="kc-form-login" action="${url.loginAction}" method="post">
                            <input type="hidden" name="login_method" value="form"/>

                            <div class="hs-field">
                                <label for="identifier">Tài khoản</label>
                                <input id="identifier" name="identifier" type="text"
                                       placeholder="Số điện thoại, CMND hoặc CCCD"
                                       autocomplete="username"
                                       value="${submittedIdentifier!''}" autofocus/>
                            </div>

                            <div class="hs-field">
                                <label for="password">Mật khẩu</label>
                                <div class="hs-field-pw">
                                    <input id="password" name="password" type="password"
                                           autocomplete="current-password"/>
                                    <button type="button" class="hs-pw-toggle"
                                            onclick="var i=document.getElementById('password');i.type=i.type==='password'?'text':'password';this.textContent=i.type==='password'?'👁':'🙈'">
                                        👁
                                    </button>
                                </div>
                            </div>

                            <label class="hs-remember">
                                <input type="checkbox" name="rememberMe"/> Duy trì đăng nhập
                            </label>

                            <button class="hs-submit" type="submit">ĐĂNG NHẬP</button>
                        </form>

                        <p class="hs-forgot"><a href="${url.loginResetCredentialsUrl!'#'}">Quên mật khẩu?</a></p>
                    </section>

                    <div class="hs-divider"></div>

                    <!-- QR side -->
                    <section class="hs-qr-side">
                        <div id="qr-code-container" aria-live="polite"></div>
                        <p class="hs-qr-label">Đăng nhập bằng QR Code</p>
                        <p class="hs-qr-sub">Sử dụng ứng dụng Hue-S để quét mã QR</p>
                        <p id="qr-status"></p>
                        <button id="qr-refresh-btn" class="hs-qr-refresh" type="button" hidden>L�m m?i QR</button>

                        <form id="kc-qr-login-form" action="${url.loginAction}" method="post" hidden>
                            <input type="hidden" name="qr_check" value="1"/>
                            <input type="hidden" name="qr_secret" value="${qrSecret}"/>
                        </form>
                    </section>
                </div>
            </div>

            <div class="hs-footer">
                <div>Bạn chưa có tài khoản? <a href="${url.registrationUrl!'#'}">Đăng ký</a></div>
                <div>Tổng đài hỗ trợ: <a href="tel:19001075">1900 1075</a></div>
            </div>
        </div>

        <script nonce="${cspNonce!}" src="https://cdnjs.cloudflare.com/ajax/libs/qrcodejs/1.0.0/qrcode.min.js"></script>
        <script nonce="${cspNonce!}">
            (function () {
                var qrContainer = document.getElementById("qr-code-container");
                var status = document.getElementById("qr-status");
                var refreshBtn = document.getElementById("qr-refresh-btn");
                var qrForm = document.getElementById("kc-qr-login-form");
                var qrSecretInput = qrForm ? qrForm.querySelector("input[name='qr_secret']") : null;
                var qrData = JSON.stringify({
                    rootSessionId: "${rootSessionId?js_string}",
                    tabId: "${tabId?js_string}",
                    clientId: "${clientId?js_string}",
                    secret: "${qrSecret?js_string}"
                });
                var poller = null;

                if (typeof QRCode === "undefined") {
                    status.textContent = "QR unavailable. Please refresh.";
                    if (refreshBtn) refreshBtn.hidden = false;
                    return;
                }

                var realmPathMatch = window.location.pathname.match(/^\/realms\/[^\/]+/);
                var realmBasePath = realmPathMatch ? realmPathMatch[0] : "/realms/${realm.name?js_string}";

                var statusUrl = realmBasePath + "/qr-login/status?rootSessionId="
                    + encodeURIComponent("${rootSessionId?js_string}")
                    + "&tabId="
                    + encodeURIComponent("${tabId?js_string}")
                    + "&clientId="
                    + encodeURIComponent("${clientId?js_string}");
                var refreshUrl = realmBasePath + "/qr-login/refresh?rootSessionId="
                    + encodeURIComponent("${rootSessionId?js_string}")
                    + "&tabId="
                    + encodeURIComponent("${tabId?js_string}")
                    + "&clientId="
                    + encodeURIComponent("${clientId?js_string}");

                function renderQr(rawQrData) {
                    qrContainer.innerHTML = "";
                    new QRCode(qrContainer, {
                        text: rawQrData,
                        width: 160,
                        height: 160,
                        colorDark: "#000000",
                        colorLight: "#ffffff",
                        correctLevel: QRCode.CorrectLevel.H
                    });
                }

                function stopPolling() {
                    if (poller) {
                        window.clearInterval(poller);
                        poller = null;
                    }
                }

                function startPolling() {
                    stopPolling();
                    poller = window.setInterval(function () {
                        fetch(statusUrl, {
                            method: "GET",
                            headers: {"Accept": "application/json"},
                            cache: "no-store",
                            credentials: "same-origin"
                        })
                            .then(function (r) {
                                if (r.status === 404 || r.status === 410) {
                                    stopPolling();
                                    status.textContent = "QR expired. Click refresh.";
                                    if (refreshBtn) refreshBtn.hidden = false;
                                    return null;
                                }
                                if (!r.ok) return null;
                                return r.json();
                            })
                            .then(function (data) {
                                if (data && data.authenticated === true) {
                                    stopPolling();
                                    status.textContent = "Authenticated. Signing in...";
                                    qrForm.submit();
                                }
                            })
                            .catch(function () {
                                stopPolling();
                                status.textContent = "Cannot check QR. Click refresh.";
                                if (refreshBtn) refreshBtn.hidden = false;
                            });
                    }, 3000);
                }

                function refreshQr() {
                    status.textContent = "Refreshing QR...";
                    fetch(refreshUrl, {
                        method: "POST",
                        headers: {"Accept": "application/json"},
                        cache: "no-store",
                        credentials: "same-origin"
                    })
                        .then(function (r) {
                            if (!r.ok) throw new Error("refresh failed");
                            return r.json();
                        })
                        .then(function (data) {
                            if (!data || !data.secret) throw new Error("missing secret");
                            qrData = JSON.stringify({
                                rootSessionId: "${rootSessionId?js_string}",
                                tabId: "${tabId?js_string}",
                                clientId: "${clientId?js_string}",
                                secret: data.secret
                            });
                            if (qrSecretInput) {
                                qrSecretInput.value = data.secret;
                            }
                            renderQr(qrData);
                            status.textContent = "";
                            if (refreshBtn) refreshBtn.hidden = true;
                            startPolling();
                        })
                        .catch(function () {
                            status.textContent = "Cannot refresh QR now. Please reload page.";
                            if (refreshBtn) refreshBtn.hidden = false;
                        });
                }

                renderQr(qrData);
                startPolling();

                if (refreshBtn) {
                    refreshBtn.addEventListener("click", function () {
                        refreshQr();
                    });
                }
            })();
        </script>
    </#if>
</@layout.registrationLayout>















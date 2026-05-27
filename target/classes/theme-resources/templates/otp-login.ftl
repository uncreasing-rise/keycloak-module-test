<#import "template.ftl" as layout>
<@layout.registrationLayout displayInfo=false displayMessage=false; section>
    <#if section = "header">
        <style>
            #kc-page-title,
            #kc-username,
            #kc-username-wrapper,
            #kc-attempted-username,
            #kc-attempted-username-wrapper,
            #reset-login,
            .login-pf-header,
            .login-pf-header *,
            .pf-v5-c-login__main-header,
            .pf-v5-c-login__main-header * {
                display: none !important;
                height: 0 !important;
                min-height: 0 !important;
                margin: 0 !important;
                padding: 0 !important;
                overflow: hidden !important;
            }
        </style>
        <script nonce="${cspNonce!}">
            (function () {
                function hideIdentifiedUserHeader() {
                    [
                        "#kc-page-title",
                        "#kc-username",
                        "#kc-username-wrapper",
                        "#kc-attempted-username",
                        "#kc-attempted-username-wrapper",
                        "#reset-login",
                        ".login-pf-header",
                        ".pf-v5-c-login__main-header"
                    ].forEach(function (selector) {
                        document.querySelectorAll(selector).forEach(function (node) {
                            node.style.setProperty("display", "none", "important");
                            node.style.setProperty("height", "0", "important");
                            node.style.setProperty("margin", "0", "important");
                            node.style.setProperty("padding", "0", "important");
                            node.style.setProperty("overflow", "hidden", "important");
                        });
                    });
                }

                if (document.readyState === "loading") {
                    document.addEventListener("DOMContentLoaded", hideIdentifiedUserHeader);
                } else {
                    hideIdentifiedUserHeader();
                }
            })();
        </script>
    <#elseif section = "show-username">
        <style>
            .pf-v5-c-form:has(#kc-attempted-username),
            .pf-v5-c-form__group:has(#kc-attempted-username),
            .pf-v5-c-input-group:has(#kc-attempted-username),
            #kc-attempted-username,
            #reset-login {
                display: none !important;
                height: 0 !important;
                min-height: 0 !important;
                margin: 0 !important;
                padding: 0 !important;
                overflow: hidden !important;
            }
        </style>
        <script nonce="${cspNonce!}">
            (function () {
                function removeIdentifiedUserBlock() {
                    var attempted = document.getElementById("kc-attempted-username");
                    if (!attempted) return;

                    var group = attempted.closest(".pf-v5-c-form");
                    if (!group) {
                        group = attempted.closest(".pf-v5-c-form__group");
                    }
                    if (!group) {
                        group = attempted.parentElement;
                    }
                    if (group) {
                        group.remove();
                    }
                }

                removeIdentifiedUserBlock();
                new MutationObserver(removeIdentifiedUserBlock)
                    .observe(document.documentElement, { childList: true, subtree: true });
            })();
        </script>
    <#elseif section = "form">
        <style>
            :root {
                color-scheme: light;
                --c-text: #1a2236;
                --c-muted: #6b7a99;
                --c-accent: #1a73e8;
                --c-accent-dark: #1558b0;
                --c-border: #dde3f0;
                --c-card: #ffffff;
                --c-error: #c0392b;
                --c-error-bg: #fff2f0;
            }

            html,
            body {
                overflow: hidden;
            }

            body {
                margin: 0;
                min-height: 100dvh;
                font-family: "Segoe UI", "Noto Sans", Arial, sans-serif;
                color: var(--c-text);
                background: #2d3a4a;
            }

            #kc-header,
            #kc-header-wrapper,
            #kc-page-title,
            .login-pf-header,
            .pf-v5-c-login__header {
                display: none !important;
            }

            /* Keycloak may inject identified-user banner once context.setUser(...) is set. */
            #kc-username,
            #kc-username-wrapper,
            #kc-attempted-username,
            #kc-attempted-username-wrapper,
            .pf-v5-c-form:has(#kc-attempted-username),
            .pf-v5-c-form__group:has(#kc-attempted-username),
            .pf-v5-c-input-group:has(#kc-attempted-username),
            #reset-login,
            .login-pf-signup,
            .login-pf-header .instruction,
            .pf-v5-c-login__main-header-desc {
                display: none !important;
            }

            .pf-v5-c-login,
            .pf-v5-c-login__container,
            .pf-v5-c-login__main,
            .pf-v5-c-login__main-body,
            .pf-v5-c-login__main-footer {
                all: unset !important;
                display: block !important;
            }

            .login-pf-header,
            .pf-v5-c-login__main-header,
            .pf-v5-c-login__main-header > *,
            .pf-v5-c-login__main-header-desc,
            .pf-v5-c-login__main-header-utilities,
            .pf-v5-c-login__main-header-utilities-item,
            #kc-page-title,
            #kc-username,
            #kc-username-wrapper,
            #kc-attempted-username,
            #kc-attempted-username-wrapper,
            .pf-v5-c-form:has(#kc-attempted-username),
            .pf-v5-c-form__group:has(#kc-attempted-username),
            .pf-v5-c-input-group:has(#kc-attempted-username),
            #reset-login {
                display: none !important;
                height: 0 !important;
                min-height: 0 !important;
                margin: 0 !important;
                padding: 0 !important;
                overflow: hidden !important;
            }

            .hs-shell {
                min-height: 100dvh;
                display: flex;
                flex-direction: column;
                align-items: center;
                justify-content: flex-start;
                padding: 16px 16px 10px;
                box-sizing: border-box;
            }

            .hs-site-title {
                font-size: 26px;
                font-weight: 800;
                letter-spacing: 0.04em;
                color: #4db8ff;
                margin: 0 0 12px;
                text-align: center;
            }

            .hs-card {
                width: 100%;
                max-width: 500px;
                background: var(--c-card);
                border-radius: 12px;
                box-shadow: 0 8px 32px rgba(0, 0, 0, 0.28);
                overflow: hidden;
            }

            .hs-back {
                display: inline-flex;
                align-items: center;
                gap: 6px;
                padding: 14px 20px;
                font-size: 14px;
                color: var(--c-muted);
                text-decoration: none;
                border: none;
                border-bottom: 1px solid var(--c-border);
                width: 100%;
                box-sizing: border-box;
                background: transparent;
                cursor: pointer;
                text-align: left;
                font-family: inherit;
            }

            .hs-back:hover {
                color: var(--c-accent);
            }

            .hs-body {
                display: flex;
                justify-content: center;
                width: 100%;
            }

            .hs-form-side {
                width: 100%;
                padding: 24px;
                box-sizing: border-box;
            }

            .hs-form-title {
                margin: 0 0 12px;
                font-size: 20px;
                font-weight: 700;
                text-align: center;
                color: var(--c-text);
            }

            .hs-desc {
                margin: 0 0 16px;
                font-size: 13px;
                color: var(--c-muted);
                text-align: center;
                line-height: 1.5;
            }

            .hs-alert {
                background: var(--c-error-bg);
                border: 1px solid rgba(192, 57, 43, 0.3);
                color: var(--c-error);
                border-radius: 8px;
                padding: 10px 14px;
                font-size: 13px;
                margin-bottom: 10px;
                line-height: 1.45;
            }

            .hs-field {
                margin-bottom: 10px;
            }

            .hs-field label {
                display: block;
                font-size: 13px;
                font-weight: 600;
                color: var(--c-text);
                margin-bottom: 6px;
            }

            .hs-field input[type="text"] {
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

            .hs-resend {
                display: flex;
                align-items: center;
                gap: 4px;
                margin-bottom: 18px;
                font-size: 13px;
                color: var(--c-muted);
            }

            .hs-resend button {
                border: none;
                background: transparent;
                padding: 0;
                color: var(--c-accent);
                font-size: 13px;
                font-weight: 600;
                cursor: pointer;
                font-family: inherit;
            }

            .hs-resend button:hover {
                text-decoration: underline;
            }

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

            @media (max-width: 560px) {
                .hs-shell {
                    padding: 12px;
                }

                .hs-form-side {
                    padding: 20px;
                }
            }
        </style>

        <div class="hs-shell">
            <p class="hs-site-title">HUE-S SSO</p>

            <div class="hs-card">
                <form id="kc-back-form" action="${url.loginAction}" method="post">
                    <input type="hidden" name="back_to_phone" value="true"/>
                    <button class="hs-back" type="submit">&#8249; Quay lại</button>
                </form>

                <div class="hs-body">
                    <section class="hs-form-side">
                        <h2 class="hs-form-title">Xác thực OTP</h2>

                        <#if maskedPhone?has_content>
                            <p class="hs-desc">
                                Vui lòng nhập mã xác thực được gửi tới số điện thoại ${maskedPhone}.
                                Có thể mất một khoảng thời gian để nhận mã.
                            </p>
                        <#else>
                            <p class="hs-desc">
                                Vui lòng nhập mã OTP đã được gửi tới số điện thoại của bạn.
                            </p>
                        </#if>

                        <#if message?has_content && message.type = "error">
                            <div class="hs-alert" role="alert">
                                ${message.summary}
                            </div>
                        </#if>

                        <form id="kc-otp-verify-form" action="${url.loginAction}" method="post">
                            <div class="hs-field">
                                <label for="otp">Mã OTP</label>
                                <input
                                        id="otp"
                                        name="otp"
                                        type="text"
                                        maxlength="6"
                                        inputmode="numeric"
                                        pattern="[0-9]*"
                                        autocomplete="one-time-code"
                                        autofocus
                                />
                            </div>

                            <div class="hs-resend">
                                <span>Chưa nhận được mã OTP?</span>
                                <button type="submit" name="resend_otp" value="true">Gửi lại</button>
                            </div>

                            <button class="hs-submit" type="submit">
                                GỬI
                            </button>
                        </form>
                    </section>
                </div>
            </div>

            <div class="hs-footer">
                <div>
                    Bạn chưa có tài khoản?
                    <a href="${url.registrationUrl!'#'}">Đăng ký</a>
                </div>

                <div>
                    Tổng đài hỗ trợ:
                    <a href="tel:19001075">1900 1075</a>
                </div>
            </div>
        </div>
    </#if>
</@layout.registrationLayout>

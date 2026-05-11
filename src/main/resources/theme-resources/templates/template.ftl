<#macro registrationLayout bodyClass="" displayInfo=false displayMessage=true displayRequiredFields=false>
    <!DOCTYPE html>
    <html>
    <head>
        <meta charset="utf-8">
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <title>${title!}</title>
        <style>
            :root {
                color-scheme: light;
                --hues-bg-start: #eef5ff;
                --hues-bg-end: #e8faf5;
                --hues-card: #ffffff;
                --hues-text: #122036;
                --hues-muted: #58677d;
                --hues-border: #dbe6f5;
                --hues-primary: #0f766e;
                --hues-primary-dark: #0d5e58;
                --hues-shadow: 0 20px 45px rgba(17, 34, 68, 0.14);
                --hues-error: #a42219;
                --hues-error-bg: #fff3f2;
            }

            * {
                box-sizing: border-box;
            }

            body {
                margin: 0;
                min-height: 100vh;
                font-family: "Segoe UI Variable Text", "Segoe UI", "Noto Sans", sans-serif;
                color: var(--hues-text);
                background: radial-gradient(circle at 12% 10%, rgba(15, 118, 110, 0.12), transparent 34%),
                radial-gradient(circle at 88% 92%, rgba(59, 130, 246, 0.16), transparent 32%),
                linear-gradient(145deg, var(--hues-bg-start), var(--hues-bg-end));
            }

            .hues-page {
                min-height: 100vh;
                display: flex;
                align-items: center;
                justify-content: center;
                padding: 28px 16px;
            }

            .hues-auth-card {
                width: min(960px, 100%);
                background: var(--hues-card);
                border: 1px solid var(--hues-border);
                border-radius: 18px;
                padding: 0;
                box-shadow: var(--hues-shadow);
                overflow: hidden;
            }

            .hues-auth-title {
                margin: 0 0 6px;
                font-size: clamp(26px, 4vw, 34px);
                font-weight: 800;
                letter-spacing: -0.02em;
                line-height: 1.1;
            }

            .hues-auth-subtitle {
                margin: 0 0 18px;
                color: var(--hues-muted);
                line-height: 1.5;
            }

            .hues-alert {
                border: 1px solid rgba(164, 34, 25, 0.28);
                background: var(--hues-error-bg);
                color: var(--hues-error);
                border-radius: 10px;
                padding: 11px 13px;
                margin: 0 0 14px;
                line-height: 1.45;
                font-size: 14px;
            }

            .hues-auth-card label {
                display: block;
                font-size: 14px;
                font-weight: 700;
                margin: 0 0 8px;
            }

            .hues-auth-card input[type="text"],
            .hues-auth-card input[type="password"] {
                width: 100%;
                min-height: 46px;
                border: 1px solid var(--hues-border);
                border-radius: 10px;
                padding: 10px 12px;
                font-size: 15px;
                color: var(--hues-text);
                outline: none;
                transition: border-color .15s ease, box-shadow .15s ease;
            }

            .hues-auth-card input[type="text"]:focus,
            .hues-auth-card input[type="password"]:focus {
                border-color: var(--hues-primary);
                box-shadow: 0 0 0 4px rgba(15, 118, 110, 0.16);
            }

            .hues-auth-card input[type="submit"],
            .hues-auth-card button[type="submit"] {
                width: 100%;
                min-height: 46px;
                border: 0;
                border-radius: 10px;
                background: linear-gradient(135deg, var(--hues-primary), #0d9488);
                color: #ffffff;
                font-size: 15px;
                font-weight: 800;
                cursor: pointer;
            }

            .hues-auth-card input[type="submit"]:hover,
            .hues-auth-card button[type="submit"]:hover {
                background: linear-gradient(135deg, var(--hues-primary-dark), var(--hues-primary));
            }
        </style>
    </head>
    <body class="${bodyClass}">
    <main class="hues-page">
        <section class="hues-auth-card">
            <div id="kc-header">
                <#nested "header">
            </div>
            <#if displayMessage && message?has_content>
                <div class="hues-alert" role="alert">${message.summary}</div>
            </#if>
            <div id="kc-content">
                <#nested "form">
            </div>
            <#if displayInfo>
                <div id="kc-info">
                    <#nested "info">
                </div>
            </#if>
        </section>
    </main>
    </body>
    </html>
</#macro>

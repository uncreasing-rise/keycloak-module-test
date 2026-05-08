<#macro registrationLayout bodyClass="" displayInfo=false displayMessage=true displayRequiredFields=false>
<!DOCTYPE html>
<html>
<head>
    <meta charset="utf-8">
    <title>${title!}</title>
    <#if properties.styles?has_content>
        <#list properties.styles?split(' ') as style>
            <link href="${url.resourcesPath}/${style}" rel="stylesheet" />
        </#list>
    </#if>
</head>
<body class="${bodyClass}">
    <div id="kc-header">
        <#nested "header">
    </div>
    <div id="kc-content">
        <#if displayMessage && message?has_content>
            <div class="alert-${message.type}">
                ${message.summary}
            </div>
        </#if>
        <#nested "form">
        <#if displayInfo>
            <div id="kc-info">
                <#nested "info">
            </div>
        </#if>
    </div>
</body>
</html>
</#macro>

<#macro registrationLayout bodyClass="" displayInfo=false displayMessage=true displayRequiredFields=false>
<!DOCTYPE html>
<html>
<head>
    <meta charset="utf-8">
    <title>${title!}</title>
</head>
<body class="${bodyClass}">
    <#nested "header">
    <#nested "form">
    <#if displayInfo>
        <#nested "info">
    </#if>
</body>
</html>
</#macro>

<#import "template.ftl" as layout>
<@layout.registrationLayout; section>
    <#if section = "header">
        <h1 class="hues-auth-title">Security Check</h1>
        <p class="hues-auth-subtitle">Please answer your configured security question to continue.</p>
    <#elseif section = "form">
        <form action="${url.loginAction}" method="post">
            <div style="margin-bottom: 16px;">
                <label>${question}</label>
                <input type="text" name="answer" autofocus />
            </div>
            <input type="submit" value="Submit" />
        </form>
    </#if>
</@layout.registrationLayout>

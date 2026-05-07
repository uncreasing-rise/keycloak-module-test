<#import "template.ftl" as layout>
<@layout.registrationLayout; section>
    <#if section = "header">
        Security Check
    <#elseif section = "form">
        <form action="${url.loginAction}" method="post">
            <div>
                <label>${question}</label>
                <input type="text" name="answer" autofocus />
            </div>
            <input type="submit" value="Submit" />
        </form>
    </#if>
</@layout.registrationLayout>``
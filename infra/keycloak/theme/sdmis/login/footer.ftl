<#macro content>
  <#if pageId == "login">
    <p class="forgotten-password"><strong>${msg("forgottenPasswordQuestion")}</strong> ${msg("forgottenPasswordAnswer")}</p>
  </#if>
  <#if (client.baseUrl)?has_content>
    <p class="legal-notice"><a href="${client.baseUrl}legal-notice">${msg("legalNotice")}</a></p>
  </#if>
</#macro>

<#macro content>
  <#if pageId == "login" || pageId == "login-update-password">
    <div id="form-messages" hidden
      data-username="${msg("missingUsername")}"
      data-password="${msg("missingPassword")}"
      data-password-new="${msg("missingNewPassword")}"
      data-password-confirm="${msg("missingPasswordConfirm")}"
      data-different="${msg("notMatchPasswordMessage")}"
      <#if (passwordPolicies.length)??>
        data-minimum-length="${passwordPolicies.length?c}"
        data-too-short="${msg("invalidPasswordMinLengthMessage", passwordPolicies.length?c)}"
      </#if>
    ></div>
  </#if>
  <#if pageId == "login">
    <p class="forgotten-password"><strong>${msg("forgottenPasswordQuestion")}</strong> ${msg("forgottenPasswordAnswer")}</p>
  </#if>
  <#if realm.internationalizationEnabled && locale.supported?size gt 1>
    <details class="language-menu">
      <summary>
        <span class="language-menu-label">${msg("languages")}</span>
        ${msg("languageName_" + locale.currentLanguageTag)}
        <svg viewBox="0 0 24 24" width="18" height="18" aria-hidden="true"><path d="M7 10l5 5 5-5" /></svg>
      </summary>
      <ul>
        <#list locale.supported?sort_by("languageTag")?reverse as language>
          <li>
            <a href="${language.url}" lang="${language.languageTag}"<#if language.languageTag == locale.currentLanguageTag> aria-current="true"</#if>>
              ${msg("languageName_" + language.languageTag)}
              <#if language.languageTag == locale.currentLanguageTag>
                <svg viewBox="0 0 24 24" width="18" height="18" aria-hidden="true"><path d="M5 12.5l4.5 4.5L19 7.5" /></svg>
              </#if>
            </a>
          </li>
        </#list>
      </ul>
    </details>
  </#if>
  <#if (client.baseUrl)?has_content>
    <p class="legal-notice"><a href="${client.baseUrl}legal-notice">${msg("legalNotice")}</a></p>
  </#if>
</#macro>

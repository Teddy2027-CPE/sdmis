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
  <#if (client.baseUrl)?has_content>
    <button type="button" class="theme-button" data-application-address="${client.baseUrl}">
      <span class="to-dark">
        <span class="hidden-label">${msg("showDarkTheme")}</span>
        <svg viewBox="0 0 24 24" width="20" height="20" aria-hidden="true"><path d="M19.8 14.6A8.3 8.3 0 1 1 9.4 4.2a6.6 6.6 0 0 0 10.4 10.4z" /></svg>
      </span>
      <span class="to-light">
        <span class="hidden-label">${msg("showLightTheme")}</span>
        <svg viewBox="0 0 24 24" width="20" height="20" aria-hidden="true"><path d="M12 8a4 4 0 1 1-2.8 1.2M12 2.5v2M12 19.5v2M2.5 12h2M19.5 12h2M5.3 5.3l1.4 1.4M17.3 17.3l1.4 1.4M5.3 18.7l1.4-1.4M17.3 6.7l1.4-1.4" /></svg>
      </span>
    </button>
  </#if>
  <#if realm.internationalizationEnabled && locale.supported?size gt 1>
    <details class="language-menu">
      <summary>
        <span class="hidden-label">${msg("languages")}</span>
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

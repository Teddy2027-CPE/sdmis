<#macro content>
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
</#macro>

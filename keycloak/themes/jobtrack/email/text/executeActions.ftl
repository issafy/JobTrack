<#ftl output_format="plainText">
<#if user?? && user.firstName?has_content>${msg("jtBonjourNom", user.firstName)}<#else>${msg("jtBonjour")}</#if>

${msg("jtActionsTexte")}
<#if requiredActions??><#list requiredActions as action>
- ${msg("requiredAction.${action}")}</#list>
</#if>
${msg("jtActionsBouton")} :
${link}

${msg("jtLienExpire", linkExpirationFormatter(linkExpiration))} ${msg("jtActionsIgnorer")}

--
${msg("jtPied")}

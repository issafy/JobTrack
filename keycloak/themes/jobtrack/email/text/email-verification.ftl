<#ftl output_format="plainText">
<#if user?? && user.firstName?has_content>${msg("jtBonjourNom", user.firstName)}<#else>${msg("jtBonjour")}</#if>

${msg("jtVerifTexte")}

${msg("jtVerifBouton")} :
${link}

${msg("jtLienExpire", linkExpirationFormatter(linkExpiration))} ${msg("jtVerifIgnorer")}

--
${msg("jtPied")}

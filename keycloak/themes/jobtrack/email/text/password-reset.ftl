<#ftl output_format="plainText">
<#if user?? && user.firstName?has_content>${msg("jtBonjourNom", user.firstName)}<#else>${msg("jtBonjour")}</#if>

${msg("jtMdpTexte")}

${msg("jtMdpBouton")} :
${link}

${msg("jtLienExpire", linkExpirationFormatter(linkExpiration))} ${msg("jtMdpIgnorer")}

--
${msg("jtPied")}

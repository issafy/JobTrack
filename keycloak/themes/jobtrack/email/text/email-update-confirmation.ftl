<#ftl output_format="plainText">
<#if user?? && user.firstName?has_content>${msg("jtBonjourNom", user.firstName)}<#else>${msg("jtBonjour")}</#if>

${msg("jtNouvelleAdresseTexte", newEmail)}

${msg("jtNouvelleAdresseBouton")} :
${link}

${msg("jtLienExpire", linkExpirationFormatter(linkExpiration))} ${msg("jtNouvelleAdresseIgnorer")}

--
${msg("jtPied")}

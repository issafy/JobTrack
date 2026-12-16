<#-- Mise en page des e-mails JobTrack. Tableaux et styles en ligne : seule forme fiable dans les messageries.
     emailLayout est aussi utilisé tel quel par les autres e-mails de Keycloak (alertes de sécurité…). -->
<#macro emailLayout titre="">
<!DOCTYPE html>
<html lang="${locale.language}">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<meta name="color-scheme" content="light">
<title>${realmName}</title>
</head>
<body style="margin:0;padding:0;background-color:#f4f3ef;">
<table role="presentation" width="100%" cellpadding="0" cellspacing="0" border="0" style="background-color:#f4f3ef;">
  <tr>
    <td align="center" style="padding:32px 12px;">
      <table role="presentation" width="100%" cellpadding="0" cellspacing="0" border="0" style="max-width:560px;">
        <tr>
          <td style="padding:0 4px 16px;font-family:'Space Grotesk',Arial,Helvetica,sans-serif;font-size:20px;font-weight:700;color:#17191f;">
            <span style="display:inline-block;width:12px;height:12px;border-radius:3px;background-color:#2b50d8;margin-right:8px;vertical-align:middle;"></span>JobTrack
          </td>
        </tr>
        <tr>
          <td style="background-color:#ffffff;border:1px solid #e2e0d8;border-radius:12px;padding:32px;font-family:Inter,Arial,Helvetica,sans-serif;font-size:15px;line-height:1.6;color:#17191f;">
            <#if titre?has_content>
              <h1 style="margin:0 0 16px;font-family:'Space Grotesk',Arial,Helvetica,sans-serif;font-size:22px;line-height:1.3;color:#17191f;">${titre}</h1>
            </#if>
            <#nested>
          </td>
        </tr>
        <tr>
          <td style="padding:16px 4px 0;font-family:Inter,Arial,Helvetica,sans-serif;font-size:12px;line-height:1.5;color:#5a5f6b;">
            ${msg("jtPied")}
          </td>
        </tr>
      </table>
    </td>
  </tr>
</table>
</body>
</html>
</#macro>

<#-- Bouton d'action (tableau : rendu identique dans Outlook, Gmail, Apple Mail) -->
<#macro bouton lien libelle>
<table role="presentation" cellpadding="0" cellspacing="0" border="0" style="margin:24px 0;">
  <tr>
    <td style="border-radius:8px;background-color:#2b50d8;">
      <a href="${lien}" target="_blank" style="display:inline-block;padding:12px 24px;font-family:Inter,Arial,Helvetica,sans-serif;font-size:15px;font-weight:600;color:#ffffff;text-decoration:none;border-radius:8px;">${libelle}</a>
    </td>
  </tr>
</table>
</#macro>

<#-- Mentions sous le bouton : durée de validité, lien en clair si le bouton ne s'affiche pas -->
<#macro mentions lien expiration ignorer>
<p style="margin:0 0 12px;color:#5a5f6b;font-size:14px;">${msg("jtLienExpire", expiration)} ${ignorer}</p>
<p style="margin:0;color:#5a5f6b;font-size:12px;word-break:break-all;">${msg("jtLienBrut")}<br><a href="${lien}" style="color:#2b50d8;">${lien}</a></p>
</#macro>

<#macro bonjour>
<p style="margin:0 0 12px;"><#if user?? && user.firstName?has_content>${msg("jtBonjourNom", user.firstName)}<#else>${msg("jtBonjour")}</#if></p>
</#macro>

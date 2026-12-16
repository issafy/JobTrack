<#import "template.ftl" as layout>
<@layout.emailLayout titre=msg("jtActionsTitre")>
  <@layout.bonjour/>
  <p style="margin:0 0 8px;">${msg("jtActionsTexte")}</p>
  <#if requiredActions??>
    <ul style="margin:0;padding-left:20px;">
      <#list requiredActions as action><li>${msg("requiredAction.${action}")}</li></#list>
    </ul>
  </#if>
  <@layout.bouton lien=link libelle=msg("jtActionsBouton")/>
  <@layout.mentions lien=link expiration=linkExpirationFormatter(linkExpiration) ignorer=msg("jtActionsIgnorer")/>
</@layout.emailLayout>

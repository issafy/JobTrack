<#import "template.ftl" as layout>
<@layout.emailLayout titre=msg("jtVerifTitre")>
  <@layout.bonjour/>
  <p style="margin:0;">${msg("jtVerifTexte")}</p>
  <@layout.bouton lien=link libelle=msg("jtVerifBouton")/>
  <@layout.mentions lien=link expiration=linkExpirationFormatter(linkExpiration) ignorer=msg("jtVerifIgnorer")/>
</@layout.emailLayout>

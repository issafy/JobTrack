<#import "template.ftl" as layout>
<@layout.emailLayout titre=msg("jtMdpTitre")>
  <@layout.bonjour/>
  <p style="margin:0;">${msg("jtMdpTexte")}</p>
  <@layout.bouton lien=link libelle=msg("jtMdpBouton")/>
  <@layout.mentions lien=link expiration=linkExpirationFormatter(linkExpiration) ignorer=msg("jtMdpIgnorer")/>
</@layout.emailLayout>

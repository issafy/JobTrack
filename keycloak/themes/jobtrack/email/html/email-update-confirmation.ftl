<#import "template.ftl" as layout>
<@layout.emailLayout titre=msg("jtNouvelleAdresseTitre")>
  <@layout.bonjour/>
  <p style="margin:0;">${msg("jtNouvelleAdresseTexte", newEmail)}</p>
  <@layout.bouton lien=link libelle=msg("jtNouvelleAdresseBouton")/>
  <@layout.mentions lien=link expiration=linkExpirationFormatter(linkExpiration) ignorer=msg("jtNouvelleAdresseIgnorer")/>
</@layout.emailLayout>

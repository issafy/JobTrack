<#-- JobTrack (copie de keycloak.v2/login-update-profile.ftl) : étape demandée juste après la vérification de
     l'adresse. Prénom et nom sont facultatifs côté Keycloak (pour que l'inscription ne les demande pas) : on les
     rend obligatoires ici. -->
<#import "template.ftl" as layout>
<#import "user-profile-commons.ftl" as userProfileCommons>
<#import "buttons.ftl" as buttons>
<@layout.registrationLayout displayMessage=messagesPerField.exists('global') displayRequiredFields=true; section>
<!-- template: login-update-profile.ftl -->
    <#if section = "header">
        ${msg("jtProfilTitre")}
    <#elseif section = "form">
        <p class="jt-profil-intro">${msg("jtProfilIntro")}</p>
        <form id="kc-update-profile-form" class="${properties.kcFormClass!}" action="${url.loginAction}" method="post">

            <@userProfileCommons.userProfileFormFields/>

            <script>
                ["firstName", "lastName"].forEach(function (nom) {
                    var champ = document.getElementById(nom);
                    if (!champ) return;
                    champ.required = true;
                    champ.setAttribute("aria-required", "true");
                    var label = document.querySelector('label[for="' + nom + '"]');
                    if (label && label.children.length === 1) {
                        label.insertAdjacentHTML("beforeend", '<span class="${properties.kcInputRequiredClass!}" aria-hidden="true">&#42;</span>');
                    }
                });
            </script>

            <@buttons.actionGroup horizontal=true>
                <@buttons.button id="kc-submit" label="doSubmit"/>
                <#if isAppInitiatedAction??>
                    <@buttons.button id="kc-cancel" label="doCancel" type="secondary" name="cancel-aia" value="true"/>
                </#if>
            </@buttons.actionGroup>
        </form>
    </#if>
</@layout.registrationLayout>


$baseUrl = "http://localhost:8080/api/government-services"

# Paste the JWT access token obtained from your BhashaSahay login.
$token = Read-Host "Enter your BhashaSahay login access token"

$headers = @{
    Authorization = "Bearer $token"
    "Content-Type" = "application/json"
}

$verifiedDate = "2026-12-09"

$services = @(
    @{
        name = "Telangana Caste / Community Certificate"
        category = "CERTIFICATES"
        authority = "TELANGANA"
        department = "Revenue Department"
        description = "Telangana provides online application services for caste and community certificates through its government service channels."
        eligibility = $null
        requiredDocuments = $null
        applicationProcess = "Visit the official Telangana State Services or MeeSeva portal and follow the current instructions for this service. Confirm the required documents, fees and processing time with the portal or an authorised MeeSeva centre."
        officialWebsite = "https://www.telangana.gov.in/services/state-services/"
        sourceUrl = "https://www.telangana.gov.in/services/state-services/"
        lastVerifiedAt = $verifiedDate
        verificationStatus = "VERIFIED"
        searchKeywords = "caste certificate, community certificate, SC certificate, ST certificate, BC certificate, OBC certificate, caste proof, caste document"
    },
    @{
        name = "Telangana Income Certificate"
        category = "CERTIFICATES"
        authority = "TELANGANA"
        department = "Revenue Department"
        description = "Telangana lists online application services for income certificates through its State Services and MeeSeva channels."
        eligibility = $null
        requiredDocuments = $null
        applicationProcess = "Visit the official Telangana State Services or MeeSeva portal and follow the current instructions. Confirm the required documents, fees and processing time through the official channel."
        officialWebsite = "https://www.telangana.gov.in/services/state-services/"
        sourceUrl = "https://www.telangana.gov.in/services/state-services/"
        lastVerifiedAt = $verifiedDate
        verificationStatus = "VERIFIED"
        searchKeywords = "income certificate, annual income proof, family income certificate, income proof, income document"
    },
    @{
        name = "Telangana Residence / Domicile Certificate"
        category = "CERTIFICATES"
        authority = "TELANGANA"
        department = "Revenue Department"
        description = "Telangana lists domicile and residence certificate services through its State Services and MeeSeva channels."
        eligibility = $null
        requiredDocuments = $null
        applicationProcess = "Visit the official Telangana State Services or MeeSeva portal and select the relevant residence certificate service. Confirm the current requirements with the official channel."
        officialWebsite = "https://www.telangana.gov.in/services/state-services/"
        sourceUrl = "https://www.telangana.gov.in/services/state-services/"
        lastVerifiedAt = $verifiedDate
        verificationStatus = "VERIFIED"
        searchKeywords = "residence certificate, domicile certificate, address proof, nativity certificate, local residence proof"
    },
    @{
        name = "Telangana Birth Certificate"
        category = "CIVIL_REGISTRATION"
        authority = "TELANGANA"
        department = "Municipal Administration / MeeSeva"
        description = "Telangana MeeSeva lists birth certificate application and related birth registration services."
        eligibility = $null
        requiredDocuments = $null
        applicationProcess = "Use the official MeeSeva portal or the relevant municipal service channel. Confirm the applicable process for your municipality and whether the request is for a new certificate, correction or late registration."
        officialWebsite = "https://ts.meeseva.telangana.gov.in/TSDeptPortal/UserInterface/Services.html"
        sourceUrl = "https://www.telangana.gov.in/services/meeseva-services/"
        lastVerifiedAt = $verifiedDate
        verificationStatus = "VERIFIED"
        searchKeywords = "birth certificate, birth registration, newborn certificate, child birth record, birth details correction, late birth registration"
    },
    @{
        name = "Telangana Death Certificate"
        category = "CIVIL_REGISTRATION"
        authority = "TELANGANA"
        department = "Municipal Administration / MeeSeva"
        description = "Telangana MeeSeva lists death certificate application and related death registration services."
        eligibility = $null
        requiredDocuments = $null
        applicationProcess = "Use the official MeeSeva portal or the relevant municipal service channel. Confirm the applicable process for your municipality and whether the request is for a new certificate, correction or late registration."
        officialWebsite = "https://ts.meeseva.telangana.gov.in/TSDeptPortal/UserInterface/Services.html"
        sourceUrl = "https://www.telangana.gov.in/services/meeseva-services/"
        lastVerifiedAt = $verifiedDate
        verificationStatus = "VERIFIED"
        searchKeywords = "death certificate, death registration, deceased person's certificate, death record, late death registration"
    },
    @{
        name = "Voter Registration and EPIC Services"
        category = "IDENTITY_AND_ELECTION"
        authority = "CENTRAL"
        department = "Election Commission of India"
        description = "The Election Commission of India provides voter registration, application tracking, electronic EPIC download, electoral roll search and voter detail update services."
        eligibility = "For general voter registration, the ECI states that the applicant must be an Indian citizen, at least 18 on the applicable qualifying date and ordinarily resident in the relevant constituency. Check the ECI portal for the current rules."
        requiredDocuments = $null
        applicationProcess = "Visit the official Voters' Services Portal to register, track an application, download e-EPIC or update voter details. Use the relevant form and follow the instructions on the portal."
        officialWebsite = "https://voters.eci.gov.in/"
        sourceUrl = "https://www.eci.gov.in/voters-services-portal/"
        lastVerifiedAt = $verifiedDate
        verificationStatus = "VERIFIED"
        searchKeywords = "voter id, voter card, election card, EPIC, e-EPIC, lost voter id, duplicate voter card, new voter registration, voter registration, voter details correction, polling station"
    },
    @{
        name = "Aadhaar Online Services"
        category = "IDENTITY_AND_DOCUMENTS"
        authority = "CENTRAL"
        department = "Unique Identification Authority of India"
        description = "UIDAI provides online Aadhaar services including e-Aadhaar download, address update, Aadhaar PVC card and authentication history."
        eligibility = $null
        requiredDocuments = $null
        applicationProcess = "Visit UIDAI's official Aadhaar Online Services page and select the required service. Follow the current authentication and document instructions displayed by UIDAI."
        officialWebsite = "https://www.uidai.gov.in/en/aadhaar-online-services"
        sourceUrl = "https://www.uidai.gov.in/en/aadhaar-online-services"
        lastVerifiedAt = $verifiedDate
        verificationStatus = "VERIFIED"
        searchKeywords = "aadhaar, aadhar, aadhaar card, lost aadhaar, download aadhaar, e-aadhaar, aadhaar address update, update aadhaar, aadhaar pvc card, aadhaar authentication history"
    }
)

# Read existing records so running the script again does not create duplicates.
$existing = @(
    Invoke-RestMethod -Uri $baseUrl -Method GET -Headers $headers
)

$existingNames = @(
    $existing | ForEach-Object { $_.name }
)

foreach ($service in $services) {

    if ($existingNames -contains $service.name) {
        Write-Host "Already exists: $($service.name)" -ForegroundColor Yellow
        continue
    }

    try {
        $json = $service | ConvertTo-Json -Depth 8

        $response = Invoke-RestMethod `
            -Uri $baseUrl `
            -Method POST `
            -Headers $headers `
            -Body $json

        Write-Host "Added: $($response.name)" -ForegroundColor Green
    }
    catch {
        Write-Host "Failed: $($service.name)" -ForegroundColor Red
        Write-Host $_.Exception.Message
    }
}

Write-Host "`nGovernment service import completed." -ForegroundColor Cyan

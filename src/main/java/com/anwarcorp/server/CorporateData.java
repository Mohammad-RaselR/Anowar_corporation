package com.anwarcorp.server;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Immutable verified corporate registry facts for ANWAR CORPORATION.
 * All fields reflect verified incorporation documentation and provided office details.
 */
public final class CorporateData {

    public static final String COMPANY_NAME = "ANWAR CORPORATION";
    public static final String CORPORATE_FORM = "Limited";
    public static final String GOVERNING_ACT = "Companies Act (Act XVIII) of 1994";
    public static final String REGISTRATION_ID = "731902581";
    public static final String INCORPORATION_NUMBER = "C-174802/2019";
    public static final String INCORPORATION_DATE = "18 August 2019";
    public static final String INCORPORATION_DATE_ISO = "2019-08-18";
    public static final String CERTIFICATE_ISSUE_NUMBER = "169856";
    public static final String CERTIFICATE_ISSUE_DATE = "20/08/2019";
    public static final String CERTIFICATE_ISSUE_DATE_ISO = "2019-08-20";
    public static final String ISSUING_AUTHORITY = "Registrar of Joint Stock Companies and Firms, Bangladesh";
    public static final String SIGNATORY = "Assistant Registrar (By order of Registrar)";
    public static final String DIGITAL_SIGNATURE_NOTE =
            "This certificate is digitally signed. Please find the soft copy to verify the signature.";

    public static final String ADDRESS_FULL = "Ka 61/6 Nodda Dhaka, 1212 Bangladesh";
    public static final String ADDRESS_PREMISES = "Ka 61/6 Nodda";
    public static final String ADDRESS_CITY = "Dhaka";
    public static final String ADDRESS_POSTAL_CODE = "1212";
    public static final String ADDRESS_COUNTRY = "Bangladesh";

    private static final String CACHED_JSON = buildCompanyJson();

    private CorporateData() {
    }

    public static String toJson() {
        return CACHED_JSON;
    }

    private static String buildCompanyJson() {
        Map<String, Object> address = new LinkedHashMap<>();
        address.put("full", ADDRESS_FULL);
        address.put("premises", ADDRESS_PREMISES);
        address.put("city", ADDRESS_CITY);
        address.put("postalCode", ADDRESS_POSTAL_CODE);
        address.put("country", ADDRESS_COUNTRY);

        Map<String, Object> certificate = new LinkedHashMap<>();
        certificate.put("incorporationNumber", INCORPORATION_NUMBER);
        certificate.put("incorporationDate", INCORPORATION_DATE);
        certificate.put("incorporationDateIso", INCORPORATION_DATE_ISO);
        certificate.put("issueNumber", CERTIFICATE_ISSUE_NUMBER);
        certificate.put("issueDate", CERTIFICATE_ISSUE_DATE);
        certificate.put("issueDateIso", CERTIFICATE_ISSUE_DATE_ISO);
        certificate.put("governingAct", GOVERNING_ACT);
        certificate.put("corporateForm", CORPORATE_FORM);
        certificate.put("issuingAuthority", ISSUING_AUTHORITY);
        certificate.put("signatory", SIGNATORY);
        certificate.put("digitalSignatureNote", DIGITAL_SIGNATURE_NOTE);

        Map<String, Object> root = new LinkedHashMap<>();
        root.put("name", COMPANY_NAME);
        root.put("registrationId", REGISTRATION_ID);
        root.put("corporateForm", CORPORATE_FORM);
        root.put("address", address);
        root.put("certificateOfIncorporation", certificate);

        return JsonUtil.toJson(root);
    }
}


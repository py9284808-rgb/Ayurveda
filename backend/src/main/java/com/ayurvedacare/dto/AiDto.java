package com.ayurvedacare.dto;

import jakarta.validation.constraints.NotBlank;

public class AiDto {

    public static class AIDescriptionRequest {
        @NotBlank(message = "Product name is required")
        private String productName;

        @NotBlank(message = "Botanical ingredients are required")
        private String botanicalIngredients;

        @NotBlank(message = "Key benefits are required")
        private String keyBenefits;

        public String getProductName() { return productName; }
        public void setProductName(String productName) { this.productName = productName; }

        public String getBotanicalIngredients() { return botanicalIngredients; }
        public void setBotanicalIngredients(String botanicalIngredients) { this.botanicalIngredients = botanicalIngredients; }

        public String getKeyBenefits() { return keyBenefits; }
        public void setKeyBenefits(String keyBenefits) { this.keyBenefits = keyBenefits; }
    }

    public static class AIDescriptionResponse {
        private String generatedDescription;
        private String mandatoryDisclaimer;
        private boolean humanReviewRequired = true; // FR-25
        private int tokensUsed;

        public AIDescriptionResponse(String generatedDescription, String mandatoryDisclaimer, int tokensUsed) {
            this.generatedDescription = generatedDescription;
            this.mandatoryDisclaimer = mandatoryDisclaimer;
            this.humanReviewRequired = true;
            this.tokensUsed = tokensUsed;
        }

        public String getGeneratedDescription() { return generatedDescription; }
        public String getMandatoryDisclaimer() { return mandatoryDisclaimer; }
        public boolean isHumanReviewRequired() { return humanReviewRequired; }
        public int getTokensUsed() { return tokensUsed; }
    }

    public static class AIChatRequest {
        @NotBlank(message = "Business slug is required")
        private String businessSlug;

        @NotBlank(message = "Message cannot be empty")
        private String message;

        public String getBusinessSlug() { return businessSlug; }
        public void setBusinessSlug(String businessSlug) { this.businessSlug = businessSlug; }

        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
    }

    public static class AIChatResponse {
        private String reply;
        private boolean refusedDueToMedicalInquiry;
        private boolean disclaimerAppended;
        private int tokensUsed;

        public AIChatResponse(String reply, boolean refusedDueToMedicalInquiry, boolean disclaimerAppended, int tokensUsed) {
            this.reply = reply;
            this.refusedDueToMedicalInquiry = refusedDueToMedicalInquiry;
            this.disclaimerAppended = disclaimerAppended;
            this.tokensUsed = tokensUsed;
        }

        public String getReply() { return reply; }
        public boolean isRefusedDueToMedicalInquiry() { return refusedDueToMedicalInquiry; }
        public boolean isDisclaimerAppended() { return disclaimerAppended; }
        public int getTokensUsed() { return tokensUsed; }
    }
}

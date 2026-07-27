package com.meudindin.api.finance.service.invoiceimport;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.invoice-import")
public class InvoiceImportProperties {

    /**
     * Maximum accepted PDF size in bytes for the parse endpoint. Defaults to 10 MB.
     */
    private long maxFileSizeBytes = 10L * 1024 * 1024;

    /**
     * Maximum number of items accepted in a single batch create request.
     */
    private int maxBatchItems = 500;

    public long getMaxFileSizeBytes() {
        return maxFileSizeBytes;
    }

    public void setMaxFileSizeBytes(long maxFileSizeBytes) {
        this.maxFileSizeBytes = maxFileSizeBytes;
    }

    public int getMaxBatchItems() {
        return maxBatchItems;
    }

    public void setMaxBatchItems(int maxBatchItems) {
        this.maxBatchItems = maxBatchItems;
    }
}

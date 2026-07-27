package com.meudindin.api.finance.web;

import com.meudindin.api.common.EnvelopeResponse;
import com.meudindin.api.finance.service.FinanceSduiService;
import com.meudindin.api.finance.service.TransactionService;
import com.meudindin.api.security.CurrentUserProvider;
import com.meudindin.api.sdui.SduiEnvelopeSupport;
import com.meudindin.api.sdui.SduiScreen;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/transactions")
@Tag(name = "Transactions", description = "Transaction CRUD, batch settle/delete, and related operations")
public class TransactionController {

    private final CurrentUserProvider currentUserProvider;
    private final TransactionService transactionService;
    private final FinanceSduiService financeSduiService;

    public TransactionController(
            CurrentUserProvider currentUserProvider,
            TransactionService transactionService,
            FinanceSduiService financeSduiService
    ) {
        this.currentUserProvider = currentUserProvider;
        this.transactionService = transactionService;
        this.financeSduiService = financeSduiService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EnvelopeResponse<TransactionResponse> create(@RequestBody @Valid TransactionUpsertRequest request) {
        Long userId = currentUserProvider.userId();
        return EnvelopeResponse.of(transactionService.create(userId, request));
    }

    @GetMapping
    public EnvelopeResponse<List<TransactionResponse>> list() {
        Long userId = currentUserProvider.userId();
        return EnvelopeResponse.of(transactionService.list(userId));
    }

    @GetMapping("/{transactionId}")
    public EnvelopeResponse<TransactionResponse> getById(@PathVariable Long transactionId) {
        Long userId = currentUserProvider.userId();
        return EnvelopeResponse.of(transactionService.getById(userId, transactionId));
    }

    @GetMapping("/extract")
    public EnvelopeResponse<List<TransactionResponse>> extract(
            @RequestHeader(value = "X-From-Date", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestHeader(value = "X-To-Date", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate
    ) {
        Long userId = currentUserProvider.userId();
        return EnvelopeResponse.of(transactionService.extract(userId, fromDate, toDate));
    }

    @PutMapping("/{transactionId}")
    public EnvelopeResponse<TransactionResponse> update(
            @PathVariable Long transactionId,
            @RequestBody @Valid TransactionUpsertRequest request
    ) {
        Long userId = currentUserProvider.userId();
        return EnvelopeResponse.of(transactionService.update(userId, transactionId, request));
    }

    @DeleteMapping("/{transactionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long transactionId) {
        transactionService.delete(currentUserProvider.userId(), transactionId);
    }

    @PostMapping("/batch/settle")
    @Operation(
            summary = "Batch settle or unsettle transactions",
            description = """
                    Applies paymentDate to multiple transactions in the authenticated user's scope. \
                    A non-null paymentDate liquidates each eligible transaction; null clears paymentDate \
                    and recalculates status. Best-effort: returns succeeded ids and per-id failures. \
                    Empty batches and batches above 100 items are rejected."""
    )
    public EnvelopeResponse<TransactionBatchSettleResponse> batchSettle(
            @RequestBody @Valid TransactionBatchSettleRequest request
    ) {
        Long userId = currentUserProvider.userId();
        return EnvelopeResponse.of(transactionService.batchSettle(userId, request));
    }

    @PostMapping("/batch/delete")
    @Operation(
            summary = "Batch delete transactions",
            description = """
                    Deletes multiple transactions using SINGLE, RECURRENCE_FROM_HERE, or INSTALLMENT_GROUP \
                    scope per item, reusing the unit endpoint semantics. Best-effort with succeeded ids and \
                    per-id failures. INSTALLMENT_GROUP items for the same group are deduplicated."""
    )
    public EnvelopeResponse<TransactionBatchDeleteResponse> batchDelete(
            @RequestBody @Valid TransactionBatchDeleteRequest request
    ) {
        Long userId = currentUserProvider.userId();
        return EnvelopeResponse.of(transactionService.batchDelete(userId, request));
    }

    @DeleteMapping("/{transactionId}/recurrence/from-here")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteRecurrenceFromHere(@PathVariable Long transactionId) {
        transactionService.deleteRecurrenceFromHere(currentUserProvider.userId(), transactionId);
    }

    @PostMapping("/{transactionId}/cancel")
    public EnvelopeResponse<TransactionResponse> cancel(@PathVariable Long transactionId) {
        Long userId = currentUserProvider.userId();
        return EnvelopeResponse.of(transactionService.cancel(userId, transactionId));
    }

    @DeleteMapping("/groups/{groupId}/installments")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteInstallmentGroup(@PathVariable Long groupId) {
        transactionService.deleteInstallmentGroup(currentUserProvider.userId(), groupId);
    }

    @GetMapping("/groups/{groupId}/installments")
    public EnvelopeResponse<List<TransactionResponse>> listInstallmentGroup(@PathVariable Long groupId) {
        Long userId = currentUserProvider.userId();
        return EnvelopeResponse.of(transactionService.listInstallmentGroup(userId, groupId));
    }

    @PutMapping("/groups/{groupId}/installments")
    public EnvelopeResponse<List<TransactionResponse>> updateInstallmentGroup(
            @PathVariable Long groupId,
            @RequestBody @Valid InstallmentGroupUpdateRequest request
    ) {
        Long userId = currentUserProvider.userId();
        return EnvelopeResponse.of(transactionService.updateInstallmentGroup(userId, groupId, request));
    }

    @PostMapping("/groups/{groupId}/recurrence/deactivate")
    public EnvelopeResponse<TransactionGroupResponse> deactivateRecurrenceSeries(@PathVariable Long groupId) {
        Long userId = currentUserProvider.userId();
        return EnvelopeResponse.of(transactionService.deactivateRecurrenceSeries(userId, groupId));
    }

    @PostMapping("/{transactionId}/attachments")
    @ResponseStatus(HttpStatus.CREATED)
    public EnvelopeResponse<AttachmentResponse> addAttachment(
            @PathVariable Long transactionId,
            @RequestBody @Valid AttachmentRequest request
    ) {
        Long userId = currentUserProvider.userId();
        return EnvelopeResponse.of(transactionService.addAttachment(userId, transactionId, request));
    }

    @GetMapping("/{transactionId}/attachments")
    public EnvelopeResponse<List<AttachmentResponse>> listAttachments(@PathVariable Long transactionId) {
        Long userId = currentUserProvider.userId();
        return EnvelopeResponse.of(transactionService.listAttachments(userId, transactionId));
    }

    @PutMapping("/{transactionId}/attachments/{attachmentId}")
    public EnvelopeResponse<AttachmentResponse> updateAttachment(
            @PathVariable Long transactionId,
            @PathVariable Long attachmentId,
            @RequestBody @Valid AttachmentUpdateRequest request
    ) {
        Long userId = currentUserProvider.userId();
        return EnvelopeResponse.of(
                transactionService.updateAttachment(userId, transactionId, attachmentId, request)
        );
    }

    @DeleteMapping("/{transactionId}/attachments/{attachmentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAttachment(
            @PathVariable Long transactionId,
            @PathVariable Long attachmentId
    ) {
        transactionService.deleteAttachment(currentUserProvider.userId(), transactionId, attachmentId);
    }

    @GetMapping("/sdui/listing")
    public EnvelopeResponse<SduiScreen> sduiListing(
            @RequestHeader(value = "X-App-Version", required = false) String appVersion,
            @RequestHeader(value = "X-Client-Cohort", required = false) String cohort
    ) {
        Long userId = currentUserProvider.userId();
        List<TransactionResponse> data = transactionService.list(userId);
        SduiScreen screen = financeSduiService.listing(userId, appVersion, cohort, data);
        return SduiEnvelopeSupport.forScreen(
                screen,
                "/api/transactions/sdui/listing",
                Map.of("count", data.size())
        );
    }

    @GetMapping("/sdui/extract")
    public EnvelopeResponse<SduiScreen> sduiExtract(
            @RequestHeader(value = "X-App-Version", required = false) String appVersion,
            @RequestHeader(value = "X-Client-Cohort", required = false) String cohort,
            @RequestHeader(value = "X-From-Date", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestHeader(value = "X-To-Date", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate
    ) {
        Long userId = currentUserProvider.userId();
        List<TransactionResponse> data = transactionService.extract(userId, fromDate, toDate);
        SduiScreen screen = financeSduiService.extract(userId, appVersion, cohort, data);
        return SduiEnvelopeSupport.forScreen(
                screen,
                "/api/transactions/sdui/extract",
                Map.of("count", data.size())
        );
    }
}

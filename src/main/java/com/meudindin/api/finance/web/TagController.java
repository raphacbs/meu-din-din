package com.meudindin.api.finance.web;

import com.meudindin.api.common.EnvelopeResponse;
import com.meudindin.api.finance.service.TagService;
import com.meudindin.api.security.CurrentUserProvider;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tags")
@Tag(name = "Tags", description = "Gestão de tags do usuário autenticado")
public class TagController {

    private final CurrentUserProvider currentUserProvider;
    private final TagService tagService;

    public TagController(CurrentUserProvider currentUserProvider, TagService tagService) {
        this.currentUserProvider = currentUserProvider;
        this.tagService = tagService;
    }

    @GetMapping
    public EnvelopeResponse<List<TagSummaryResponse>> list() {
        return EnvelopeResponse.of(tagService.list(currentUserProvider.userId()));
    }

    @PutMapping
    public EnvelopeResponse<TagSummaryResponse> upsert(@RequestBody @Valid TagUpsertRequest request) {
        return EnvelopeResponse.of(
                tagService.upsert(currentUserProvider.userId(), request.name(), request.color())
        );
    }

    @PutMapping("/rename")
    public EnvelopeResponse<TagRenameResponse> rename(@RequestBody @Valid TagRenameRequest request) {
        return EnvelopeResponse.of(
                tagService.rename(currentUserProvider.userId(), request.from(), request.to())
        );
    }

    @DeleteMapping("/{tagName}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String tagName) {
        tagService.delete(currentUserProvider.userId(), tagName);
    }
}

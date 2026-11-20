package com.seaoftales.content.dto;

import com.seaoftales.content.dto.PublicChapterReaderResponse;
import java.util.Map;

public record ChapterAccessResolution(String outcome, Map<String,Object> metadata, Long price,
                                      Long walletBalance, PublicChapterReaderResponse reader) { }

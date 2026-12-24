package com.studywithbobby;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.markdown.MarkdownDocumentReader;
import org.springframework.ai.reader.markdown.config.MarkdownDocumentReaderConfig;
import org.springframework.ai.reader.ExtractedTextFormatter;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.reader.pdf.config.PdfDocumentReaderConfig;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

@Service
public class CourseLibrary {

    private static final Logger log = LoggerFactory.getLogger(CourseLibrary.class);

    private final VectorStore vectorStore;
    private final TokenTextSplitter splitter = TokenTextSplitter.builder()
            .withChunkSize(300)
            .withChunkOverlap(50)
            .build();

    public CourseLibrary(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    public LibraryFile load(String course, Resource file) {
        List<Document> documents = read(file);
        documents.forEach(d -> d.getMetadata().put("course", course));
        documents.forEach(d -> d.getMetadata().put("file", file.getFilename()));

        List<Document> parts = splitter.split(documents);

        FilterExpressionBuilder b = new FilterExpressionBuilder();
        vectorStore.delete(b.and(b.eq("course", course), b.eq("file", file.getFilename())).build());
        vectorStore.add(parts);

        log.info("{}: {} documents, {} parts | {}", file.getFilename(), documents.size(), parts.size(),
                parts.get(0).getMetadata());
        return new LibraryFile(course, file.getFilename(), documents.size(), parts.size());
    }

    private List<Document> read(Resource file) {
        if (file.getFilename().endsWith(".pdf")) {
            PdfDocumentReaderConfig config = PdfDocumentReaderConfig.builder()
                    .withPageExtractedTextFormatter(ExtractedTextFormatter.builder()
                            .withLeftAlignment(true)
                            .build())
                    .build();
            return new PagePdfDocumentReader(file, config).read();
        }
        return new MarkdownDocumentReader(file, MarkdownDocumentReaderConfig.defaultConfig()).read();
    }

    public List<CoursePart> search(String course, String question) {
        Filter.Expression onlyThisCourse = new FilterExpressionBuilder().eq("course", course).build();

        SearchRequest request = SearchRequest.builder()
                .query(question)
                .topK(3)
                .similarityThreshold(0.3)
                .filterExpression(onlyThisCourse)
                .build();

        return vectorStore.similaritySearch(request).stream()
                .map(d -> new CoursePart(d.getText(), d.getScore(), d.getMetadata()))
                .toList();
    }
}

package payroll.common.pdf;

import com.openhtmltopdf.outputdevice.helper.BaseRendererBuilder;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;

import java.io.ByteArrayOutputStream;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class PdfService {

    private final SpringTemplateEngine templateEngine;

    public byte[] createPdf(String templateName, Map<String, Object> data){

        try(ByteArrayOutputStream outputStream = new ByteArrayOutputStream()){

            Context context = new Context();
            context.setVariables(data);

            String html = templateEngine.process(templateName, context);

            PdfRendererBuilder builder = new PdfRendererBuilder();

            builder.useFont(
                    () -> getClass().getResourceAsStream("/static/fonts/NanumMyeongjo-Regular.ttf"),
                    "NanumMyeongjo", 400, BaseRendererBuilder.FontStyle.NORMAL, true
            );

            builder.useFont(
                    () -> getClass().getResourceAsStream("/static/fonts/NanumMyeongjo-Bold.ttf"),
                    "NanumMyeongjo", 700, BaseRendererBuilder.FontStyle.NORMAL, true
            );

            builder.useFont(
                    () -> getClass().getResourceAsStream("/static/fonts/NanumMyeongjo-ExtraBold.ttf"),
                    "NanumMyeongjo", 800, BaseRendererBuilder.FontStyle.NORMAL, true
            );

            String baseUri = new ClassPathResource("static/")
                    .getURL().toExternalForm();

            builder.withHtmlContent(html, baseUri);
            builder.toStream(outputStream);
            builder.run();

            return outputStream.toByteArray();
        } catch(Exception e){
            throw new IllegalStateException("PDF 생성에 실패했습니다", e);
        }
    }
}

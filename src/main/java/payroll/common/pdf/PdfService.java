package payroll.common.pdf;

import com.openhtmltopdf.outputdevice.helper.BaseRendererBuilder;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;

@Service
public class PdfService {

    public byte[] createPdf(String html){
        try(ByteArrayOutputStream outputStream = new ByteArrayOutputStream()){
            PdfRendererBuilder builder = new PdfRendererBuilder();

            builder.useFont(
                    () -> getClass().getResourceAsStream("/fonts/NanumMyeongjo-Regular.ttf"),
                    "NanumMyeongjo", 400, BaseRendererBuilder.FontStyle.NORMAL, true
            );

            builder.useFont(
                    () -> getClass().getResourceAsStream("/fonts/NanumMyeongjo-Bold.ttf"),
                    "NanumMyeongjo", 700, BaseRendererBuilder.FontStyle.NORMAL, true
            );

            builder.useFont(
                    () -> getClass().getResourceAsStream(
                            "/fonts/NanumMyeongjo-ExtraBold.ttf"),
                    "NanumMyeongjo", 800, BaseRendererBuilder.FontStyle.NORMAL, true
            );

            builder.withHtmlContent(html, null);
            builder.toStream(outputStream);
            builder.run();

            return outputStream.toByteArray();
        } catch(Exception e){
            throw new IllegalStateException("PDF 생성에 실패했습니다", e);
        }
    }
}

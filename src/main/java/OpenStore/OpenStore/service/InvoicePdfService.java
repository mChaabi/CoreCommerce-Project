package OpenStore.OpenStore.service;

import OpenStore.OpenStore.controller.web.InvoiceController;
import com.lowagie.text.Chunk;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class InvoicePdfService {

    private static final Color BRAND = new Color(0x0f, 0x4c, 0x3a), GOLD = new Color(0xc9, 0xa2, 0x4b), SOFT = new Color(0xdb, 0xe9, 0xe0);

    public byte[] render(InvoiceController.Invoice inv) {
        var o = inv.order();
        var out = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A4, 48, 48, 44, 44);
        PdfWriter.getInstance(doc, out);
        doc.open();

        Font logo = font(FontFactory.HELVETICA_BOLD, 22, BRAND), big = font(FontFactory.HELVETICA_BOLD, 20, GOLD),
                bold = font(FontFactory.HELVETICA_BOLD, 10, Color.BLACK), text = font(FontFactory.HELVETICA, 10, Color.BLACK),
                small = font(FontFactory.HELVETICA, 8.5f, Color.GRAY), white = font(FontFactory.HELVETICA_BOLD, 9, Color.WHITE);

        // header: company on the left, invoice number on the right
        PdfPTable head = table(2, 60, 40);
        PdfPCell left = cell(null, text, Element.ALIGN_LEFT);
        left.addElement(new Phrase(inv.company().name(), logo));
        for (String line : new String[]{inv.company().address(), inv.company().phone(), inv.company().email(),
                inv.company().taxId().isEmpty() ? "" : "ICE / Tax ID: " + inv.company().taxId()})
            if (!line.isEmpty()) left.addElement(new Paragraph(line, small));
        head.addCell(left);
        PdfPCell right = cell(null, text, Element.ALIGN_RIGHT);
        Paragraph t = new Paragraph("INVOICE", big); t.setAlignment(Element.ALIGN_RIGHT);
        Paragraph n = new Paragraph(inv.number(), bold); n.setAlignment(Element.ALIGN_RIGHT);
        Paragraph d = new Paragraph(inv.date(), small); d.setAlignment(Element.ALIGN_RIGHT);
        right.addElement(t); right.addElement(n); right.addElement(d);
        head.addCell(right);
        doc.add(head);

        // customer
        var a = o.shippingAddress();
        Paragraph billed = new Paragraph();
        billed.setSpacingBefore(18); billed.setSpacingAfter(14);
        billed.add(new Chunk("BILLED TO\n", small));
        billed.add(new Chunk(a.fullName() + "\n", bold));
        billed.add(new Chunk(a.street() + "\n" + a.city() + ", " + a.country() + "\n" + a.phone() + "\n" + o.customerEmail() + "\n", text));
        billed.add(new Chunk("Order " + o.orderNumber(), small));
        doc.add(billed);

        // lines
        PdfPTable lines = table(4, 50, 18, 10, 22);
        for (String h : new String[]{"DESCRIPTION", "UNIT PRICE", "QTY", "AMOUNT"}) {
            PdfPCell c = cell(h, white, h.equals("DESCRIPTION") ? Element.ALIGN_LEFT : Element.ALIGN_RIGHT);
            c.setBackgroundColor(BRAND); c.setPadding(7);
            lines.addCell(c);
        }
        for (var i : o.items()) {
            PdfPCell name = new PdfPCell(); name.setBorder(Rectangle.BOTTOM); name.setBorderColor(SOFT); name.setPadding(7);
            name.addElement(new Phrase(i.productName(), bold));
            if (!i.label().isEmpty()) name.addElement(new Phrase(i.label(), small));
            name.addElement(new Phrase("Ref. " + i.sku(), small));
            lines.addCell(name);
            lines.addCell(line(money(inv, i.unitPrice()), text));
            lines.addCell(line(String.valueOf(i.quantity()), text));
            lines.addCell(line(money(inv, i.lineTotal()), text));
        }
        doc.add(lines);

        // stamp on the left, totals on the right
        PdfPTable bottom = table(2, 50, 50);
        bottom.setSpacingBefore(16);
        Color stampColor = switch (inv.stamp().css()) { case "paid" -> new Color(0x1f, 0x9d, 0x55); case "cancelled" -> new Color(0xc0, 0x39, 0x2b); default -> GOLD; };
        PdfPCell stamp = cell(inv.stamp().text(), font(FontFactory.HELVETICA_BOLD, 14, stampColor), Element.ALIGN_CENTER);
        stamp.setBorder(Rectangle.BOX); stamp.setBorderColor(stampColor); stamp.setBorderWidth(2); stamp.setPadding(10);
        PdfPTable stampBox = table(1, 70); stampBox.setHorizontalAlignment(Element.ALIGN_LEFT); stampBox.addCell(stamp);
        PdfPCell stampHolder = new PdfPCell(stampBox); stampHolder.setBorder(Rectangle.NO_BORDER);
        bottom.addCell(stampHolder);

        PdfPTable totals = table(2, 55, 45);
        totals.addCell(plain("Subtotal", text)); totals.addCell(plainRight(money(inv, o.subtotal()), text));
        totals.addCell(plain("Delivery", text));
        totals.addCell(plainRight(o.deliveryFee().signum() == 0 ? "Free" : money(inv, o.deliveryFee()), text));
        if (inv.vat().signum() > 0) {
            totals.addCell(plain("Including VAT " + inv.vatPercent() + "%", small)); totals.addCell(plainRight(money(inv, inv.vat()), small));
        }
        PdfPCell tl = cell("TOTAL", white, Element.ALIGN_LEFT), tr = cell(money(inv, o.totalAmount()), white, Element.ALIGN_RIGHT);
        for (PdfPCell c : new PdfPCell[]{tl, tr}) { c.setBackgroundColor(BRAND); c.setPadding(9); }
        totals.addCell(tl); totals.addCell(tr);
        PdfPCell totalsHolder = new PdfPCell(totals); totalsHolder.setBorder(Rectangle.NO_BORDER);
        bottom.addCell(totalsHolder);
        doc.add(bottom);

        Paragraph thanks = new Paragraph("Thank you for shopping with us. Payment is made in cash to the courier on delivery.", small);
        thanks.setSpacingBefore(36);
        doc.add(thanks);
        doc.close();
        return out.toByteArray();
    }

    private static String money(InvoiceController.Invoice inv, BigDecimal v) {
        String n = v.setScale(2, RoundingMode.HALF_UP).toPlainString();
        return inv.currency().length() == 1 ? inv.currency() + n : inv.currency() + " " + n;
    }
    private static Font font(String family, float size, Color color) { return FontFactory.getFont(family, size, Font.NORMAL, color); }
    private static PdfPTable table(int cols, float... widths) {
        PdfPTable t = new PdfPTable(cols); t.setWidthPercentage(100);
        t.setWidths(widths.length == cols ? widths : new float[]{1});
        return t;
    }
    private static PdfPCell cell(String s, Font f, int align) {
        PdfPCell c = new PdfPCell(s == null ? new Phrase() : new Phrase(s, f));
        c.setBorder(Rectangle.NO_BORDER); c.setHorizontalAlignment(align); return c;
    }
    private static PdfPCell line(String s, Font f) {
        PdfPCell c = cell(s, f, Element.ALIGN_RIGHT);
        c.setBorder(Rectangle.BOTTOM); c.setBorderColor(SOFT); c.setPadding(7); return c;
    }
    private static PdfPCell plain(String s, Font f) { PdfPCell c = cell(s, f, Element.ALIGN_LEFT); c.setPadding(4); return c; }
    private static PdfPCell plainRight(String s, Font f) { PdfPCell c = cell(s, f, Element.ALIGN_RIGHT); c.setPadding(4); return c; }
}

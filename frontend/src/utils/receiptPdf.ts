import { jsPDF } from "jspdf";

export interface ReceiptData {
  providerLabel: string;
  serviceLabel: string;
  employeeLabel: string;
  dateTimeLabel: string;
  clientName: string;
  receiptId: string;
  receiptStatusLabel: string; // "Aprobado" | "Confirmado por prestador"
  receiptMethodLabel: string; // "Transferencia bancaria" | ...
  receiptAccentLabel: string;
  receiptAccentColor: string;
  paidAt: string;
  amountPaid: number;
  totalAmount: number;
  payingDeposit: boolean;
  isCash: boolean;
  fileNameDate: string;
}

export function downloadReceiptPdf(d: ReceiptData) {
  const doc = new jsPDF({ unit: "mm", format: "a4" });
  const total = d.totalAmount;
  const amountPaid = d.amountPaid;

  // 1. Encabezado principal (Barra oscura)
  doc.setFillColor(26, 58, 74);
  doc.rect(0, 0, 210, 38, "F");
  doc.setTextColor(255, 255, 255);
  doc.setFont("helvetica", "bold");
  doc.setFontSize(20);
  doc.text("Comprobante de pago", 16, 16);
  doc.setFont("helvetica", "normal");
  doc.setFontSize(11);
  doc.text(`${d.providerLabel} · Reserva confirmada`, 16, 24);

  // 2. Recuadro contenedor exterior
  doc.setDrawColor(217, 236, 229);
  doc.roundedRect(12, 44, 186, 220, 3, 3, "S");

  // Función interna para dibujar cada celda de datos
  const drawField = (x: number, y: number, w: number, title: string, value: string) => {
    doc.setDrawColor(217, 236, 229);
    doc.roundedRect(x, y, w, 24, 2, 2, "S");
    doc.setTextColor(102, 117, 127);
    doc.setFont("helvetica", "bold");
    doc.setFontSize(8);
    doc.text(title.toUpperCase(), x + 4, y + 6);
    doc.setTextColor(36, 50, 58);
    doc.setFont("helvetica", "normal");
    doc.setFontSize(10);
    doc.text(doc.splitTextToSize(value, w - 8).slice(0, 2), x + 4, y + 12);
  };

  // 3. Cuadrícula de información del turno
  drawField(18, 50, 84, "Comprobante", d.receiptId);
  drawField(106, 50, 84, "Estado", d.receiptStatusLabel);
  drawField(18, 78, 84, "Medio de pago", d.receiptMethodLabel);
  drawField(106, 78, 84, "Fecha de pago", d.paidAt);
  drawField(18, 106, 84, "Servicio", d.serviceLabel);
  drawField(106, 106, 84, "Profesional", d.employeeLabel);
  drawField(18, 134, 84, "Turno", d.dateTimeLabel);
  drawField(106, 134, 84, "Cliente", d.clientName);

  // 4. Fila Verde: Importe Abonado
  doc.setFillColor(225, 245, 238);
  doc.setDrawColor(185, 226, 214);
  doc.roundedRect(18, 166, 172, 20, 2, 2, "FD");
  doc.setTextColor(15, 110, 86);
  doc.setFont("helvetica", "normal");
  doc.setFontSize(11);
  doc.text(d.payingDeposit ? "Importe de Seña Abonado" : "Importe Total Abonado", 24, 178);
  doc.setFont("helvetica", "bold");
  doc.setFontSize(15);
  doc.text(`$${amountPaid.toLocaleString("es-AR", { minimumFractionDigits: 2 })}`, 184, 178, { align: "right" });

  // 5. Fila Gris Claro: Condición al llegar
  doc.setFillColor(248, 249, 250);
  doc.setDrawColor(222, 226, 230);
  doc.roundedRect(18, 192, 172, 18, 2, 2, "FD");
  doc.setFont("helvetica", "bold");
  doc.setFontSize(10);
  if (d.payingDeposit) {
    const pending = total - amountPaid;
    doc.setTextColor(133, 100, 4);
    doc.text(`AL LLEGAR SE COBRA EL RESTO: $${pending.toLocaleString("es-AR", { minimumFractionDigits: 2 })}`, 24, 203);
  } else {
    doc.setTextColor(15, 110, 86);
    doc.text("AL LLEGAR NO SE PAGA NADA", 24, 203);
  }

  // 6. Contenedor de Medio de Pago Utilizado (Tu diseño personalizado)
  doc.setFillColor(248, 249, 250);
  doc.setDrawColor(233, 236, 239);
  doc.roundedRect(18, 216, 172, 24, 2, 2, "FD");
  
  // Título de la sección
  doc.setTextColor(108, 117, 125);
  doc.setFont("helvetica", "bold");
  doc.setFontSize(8);
  doc.text("MEDIO DE PAGO UTILIZADO", 24, 224);
  
  // Nombre detallado del pago
  doc.setTextColor(36, 50, 58);
  doc.setFont("helvetica", "bold");
  doc.setFontSize(13);
  doc.text(d.receiptMethodLabel, 24, 233);
  
  // Badge/Etiqueta a la derecha (ej: TARJETA / TRANSFERENCIA)
  doc.setFillColor(255, 255, 255);
  doc.setDrawColor(d.receiptAccentColor);
  doc.roundedRect(146, 222, 36, 12, 2, 2, "S");
  
  doc.setTextColor(d.receiptAccentColor);
  doc.setFontSize(10);
  doc.text(d.receiptAccentLabel.toUpperCase(), 164, 230, { align: "center" });

  // 7. Pie de página legal
  doc.setTextColor(102, 117, 127);
  doc.setFont("helvetica", "normal");
  doc.setFontSize(8.5);
  doc.text("Documento emitido automáticamente por TurnosApp. Comprobante no fiscal.", 18, 256);

  // 8. Limpieza del nombre del cliente para el nombre del archivo
  const cleanName = d.clientName
    .toLowerCase()
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .replace(/[^a-z0-9]/g, "-")
    .replace(/-+/g, "-")
    .replace(/^-|-$/g, "");
    
  // 9. Descarga final del archivo (La última instrucción del flujo)
  doc.save(`comprobante-reserva-${d.fileNameDate}-${cleanName}.pdf`);
}
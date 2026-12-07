# Certo · Caja

Pantalla de caja de **Certo** (producto de 7 Entregas): muestra al instante, con voz, los pagos de Yape que el celular del negocio guarda en Supabase.

- `index.html`: página única. Inicia sesión con la cuenta del negocio, carga los pagos de hoy y escucha los nuevos en tiempo real.
- La clave que aparece en el código es la **publishable key** de Supabase (pública por diseño). Los datos están protegidos con reglas RLS: cada negocio solo ve sus pagos.
- "Herramientas de prueba" guarda pagos de prueba para verificar la pantalla sin el celular lector.

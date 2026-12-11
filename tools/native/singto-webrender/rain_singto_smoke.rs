/* RAIN-owned SINGTO feasibility smoke test.
 * This file is copied into the pinned WebRender crate only inside CI.
 * It is not a production Mozilla source modification or source import.
 */

use std::env;
use std::fs;
use std::rc::Rc;
use std::sync::atomic::{AtomicBool, Ordering};
use std::sync::Arc;
use std::thread;
use std::time::{Duration, Instant};

use swgl::Context;
use webrender::api::units::*;
use webrender::api::*;
use webrender::render_api::*;
use webrender::{create_webrender_instance, GlBackendConfig, GpuBackendConfig, WebRenderOptions};

struct SmokeNotifier {
    frame_ready: Arc<AtomicBool>,
}

impl RenderNotifier for SmokeNotifier {
    fn clone(&self) -> Box<dyn RenderNotifier> {
        Box::new(Self {
            frame_ready: Arc::clone(&self.frame_ready),
        })
    }

    fn wake_up(&self, _composite_needed: bool) {}

    fn new_frame_ready(
        &self,
        _document_id: DocumentId,
        _publish_id: FramePublishId,
        _params: &FrameReadyParams,
    ) {
        self.frame_ready.store(true, Ordering::Release);
    }
}

fn fail(message: impl AsRef<str>) -> ! {
    eprintln!("SINGTO_SMOKE_FAIL: {}", message.as_ref());
    std::process::exit(1);
}

fn render_frame(width: i32, height: i32) -> Result<Vec<u8>, String> {
    if width < 16 || height < 16 || width > 1024 || height > 1024 {
        return Err("Requested viewport is outside the smoke-test bounds.".to_string());
    }

    let stride = width.checked_mul(4).ok_or("RGBA stride overflow")?;
    let byte_count = (stride as usize)
        .checked_mul(height as usize)
        .ok_or("RGBA buffer size overflow")?;
    let mut framebuffer = vec![0_u8; byte_count];

    let swgl_context = Context::create();
    swgl_context.make_current();
    swgl_context.init_default_framebuffer(
        0,
        0,
        width,
        height,
        stride,
        framebuffer.as_mut_ptr() as *mut std::ffi::c_void,
    );

    let gl = Rc::new(swgl_context);
    let frame_ready = Arc::new(AtomicBool::new(false));
    let notifier = Box::new(SmokeNotifier {
        frame_ready: Arc::clone(&frame_ready),
    });

    let backend = GpuBackendConfig::Gl(GlBackendConfig::new(gl.clone()));
    let (mut renderer, sender) = create_webrender_instance(
        backend,
        notifier,
        WebRenderOptions::default(),
        None,
    )
    .map_err(|errors| format!("create_webrender_instance failed: {errors:?}"))?;

    let mut api = sender.create_api();
    let device_size = DeviceIntSize::new(width, height);
    let document_id = api.add_document(device_size);
    let pipeline_id = PipelineId(0, 0);

    let mut builder = DisplayListBuilder::new(pipeline_id);
    builder.begin(60.0);
    let space_and_clip = SpaceAndClipInfo::root_scroll(pipeline_id);
    let full_rect = LayoutRect::from_size(LayoutSize::new(width as f32, height as f32));
    let half_width = (width / 2) as f32;
    let half_height = (height / 2) as f32;

    builder.push_simple_stacking_context(
        space_and_clip.spatial_id,
        PrimitiveFlags::IS_BACKFACE_VISIBLE,
    );

    let quadrants = [
        (
            LayoutPoint::new(0.0, 0.0),
            ColorF::new(1.0, 0.0, 0.0, 1.0),
        ),
        (
            LayoutPoint::new(half_width, 0.0),
            ColorF::new(0.0, 1.0, 0.0, 1.0),
        ),
        (
            LayoutPoint::new(0.0, half_height),
            ColorF::new(0.0, 0.0, 1.0, 1.0),
        ),
        (
            LayoutPoint::new(half_width, half_height),
            ColorF::new(1.0, 1.0, 1.0, 1.0),
        ),
    ];

    for (origin, color) in quadrants {
        let rect = LayoutRect::from_origin_and_size(
            origin,
            LayoutSize::new(half_width, half_height),
        );
        builder.push_rect(
            &CommonItemProperties::new(full_rect, space_and_clip),
            rect,
            color,
        );
    }
    builder.pop_stacking_context();

    let mut transaction = Transaction::new();
    transaction.set_display_list(Epoch(0), api.get_namespace_id(), builder.end());
    transaction.set_root_pipeline(pipeline_id);
    transaction.generate_frame(0, true, false, RenderReasons::empty());
    api.send_transaction(document_id, transaction);

    let deadline = Instant::now() + Duration::from_secs(30);
    while !frame_ready.load(Ordering::Acquire) {
        renderer.update();
        renderer
            .render(device_size, 0)
            .map_err(|errors| format!("WebRender render failed: {errors:?}"))?;
        if Instant::now() >= deadline {
            return Err("Timed out waiting for WebRender frame-ready notification.".to_string());
        }
        thread::sleep(Duration::from_millis(5));
    }

    renderer.update();
    renderer
        .render(device_size, 0)
        .map_err(|errors| format!("WebRender final render failed: {errors:?}"))?;

    let framebuffer_rect = FramebufferIntRect::from_origin_and_size(
        FramebufferIntPoint::zero(),
        FramebufferIntSize::new(width, height),
    );
    let bottom_up_rgba = renderer.read_pixels_rgba8(framebuffer_rect);
    if bottom_up_rgba.len() != byte_count {
        return Err(format!(
            "Readback length mismatch: expected {byte_count}, got {}.",
            bottom_up_rgba.len()
        ));
    }

    let mut top_down_rgba = vec![0_u8; byte_count];
    for y in 0..height as usize {
        let source_y = height as usize - 1 - y;
        let source_offset = source_y * stride as usize;
        let target_offset = y * stride as usize;
        top_down_rgba[target_offset..target_offset + stride as usize]
            .copy_from_slice(&bottom_up_rgba[source_offset..source_offset + stride as usize]);
    }

    let sample = |x: usize, y: usize| -> [u8; 4] {
        let offset = (y * width as usize + x) * 4;
        [
            top_down_rgba[offset],
            top_down_rgba[offset + 1],
            top_down_rgba[offset + 2],
            top_down_rgba[offset + 3],
        ]
    };
    let inset = 4_usize;
    let expected = [
        ("top-left", sample(inset, inset), [255, 0, 0, 255]),
        (
            "top-right",
            sample(width as usize - inset - 1, inset),
            [0, 255, 0, 255],
        ),
        (
            "bottom-left",
            sample(inset, height as usize - inset - 1),
            [0, 0, 255, 255],
        ),
        (
            "bottom-right",
            sample(width as usize - inset - 1, height as usize - inset - 1),
            [255, 255, 255, 255],
        ),
    ];

    for (name, actual, wanted) in expected {
        if actual != wanted {
            return Err(format!(
                "{name} RGBA mismatch: expected {wanted:?}, got {actual:?}."
            ));
        }
    }

    // Also inspect SWGL's default framebuffer descriptor before teardown.
    let (buffer_ptr, buffer_width, buffer_height, buffer_stride) =
        swgl_context.get_color_buffer(0, true);
    if buffer_ptr.is_null()
        || buffer_width != width
        || buffer_height != height
        || buffer_stride < stride
    {
        return Err(format!(
            "SWGL framebuffer descriptor mismatch: ptr_null={}, size={}x{}, stride={}, expected={}x{} stride>={}.",
            buffer_ptr.is_null(),
            buffer_width,
            buffer_height,
            buffer_stride,
            width,
            height,
            stride
        ));
    }

    renderer.deinit();
    api.shut_down(true);
    drop(gl);
    swgl_context.destroy();

    Ok(top_down_rgba)
}

fn main() {
    let output = env::args()
        .nth(1)
        .unwrap_or_else(|| "/data/local/tmp/singto-frame.rgba".to_string());

    let width = 64;
    let height = 64;
    let rgba = render_frame(width, height).unwrap_or_else(|error| fail(error));
    fs::write(&output, &rgba).unwrap_or_else(|error| fail(format!("write frame: {error}")));

    println!(
        "SINGTO_ANDROID_ARM64_RENDER_READBACK_PASS width={} height={} stride={} format=RGBA_8888 bytes={} output={}",
        width,
        height,
        width * 4,
        rgba.len(),
        output
    );
}
